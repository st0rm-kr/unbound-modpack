package dev.modmind.unbound_integration.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Fixes a crash when switching or re-entering singleplayer worlds with Voxy World Gen V2 + C2ME:
 * {@code java.util.ConcurrentModificationException: Async update chunks} at
 * {@code ChunkGenerationManager.processPendingTickets -> ServerChunkCache.runDistanceManagerUpdates}.
 *
 * Root cause: ChunkGenerationManager is a JVM-wide singleton. When an integrated server shuts down
 * while async chunk-generation futures are still in flight, those futures later run cleanupTask()
 * and enqueue TicketOps holding the OLD ServerLevel (whose ServerChunkCache.mainThread is the dead
 * previous Server thread). On the next world's first tick, processPendingTickets() calls
 * invokeRunDistanceManagerUpdates() on that stale ServerLevel, failing C2ME's mainThread assertion.
 */
@Pseudo
@Mixin(targets = "com.ethan.voxyworldgenv2.core.ChunkGenerationManager", remap = false)
public abstract class VoxyWorldGenCleanupMixin {
    @Unique
    private static final Logger UNBOUND_VWG_LOG = LoggerFactory.getLogger("UnboundIntegration/VoxyWorldGenCompat");

    @Unique
    private static volatile Method unbound$ticketOpLevel;

    @Shadow
    private MinecraftServer server;

    @Shadow
    @Final
    private AtomicBoolean running;

    @Shadow
    @Final
    private ConcurrentLinkedQueue<?> pendingTicketOps;

    @Shadow
    @Final
    private Map<ServerLevel, ?> appliedTickets;

    @Inject(method = "initialize", at = @At("HEAD"), require = 0)
    private void unbound$clearStaleTicketsOnInit(MinecraftServer newServer, CallbackInfo ci) {
        int staleOps = pendingTicketOps.size();
        int staleApplied = appliedTickets.size();
        pendingTicketOps.clear();
        appliedTickets.clear();
        if (staleOps > 0 || staleApplied > 0) {
            UNBOUND_VWG_LOG.info("Cleared {} stale pending ticket ops and {} applied ticket maps before starting new server.",
                    staleOps, staleApplied);
        }
    }

    @Inject(method = "queueTicketAdd", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$guardQueueTicketAdd(ServerLevel level, ChunkPos pos, CallbackInfo ci) {
        if (!running.get() || level == null || server == null || level.getServer() != server) {
            ci.cancel();
        }
    }

    @Inject(method = "queueTicketRemove", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$guardQueueTicketRemove(ServerLevel level, ChunkPos pos, CallbackInfo ci) {
        if (!running.get() || level == null || server == null || level.getServer() != server) {
            ci.cancel();
        }
    }

    @Inject(method = "processPendingTickets", at = @At("HEAD"), require = 0)
    private void unbound$purgeStalePendingTickets(CallbackInfo ci) {
        if (pendingTicketOps.isEmpty()) return;
        MinecraftServer current = this.server;
        if (current == null || !running.get()) {
            pendingTicketOps.clear();
            return;
        }
        int dropped = 0;
        var it = pendingTicketOps.iterator();
        while (it.hasNext()) {
            Object op = it.next();
            if (op == null) {
                it.remove();
                continue;
            }
            ServerLevel opLevel = unbound$extractLevel(op);
            if (opLevel == null || opLevel.getServer() != current) {
                it.remove();
                dropped++;
            }
        }
        if (dropped > 0) {
            UNBOUND_VWG_LOG.warn("Dropped {} stale VoxyWorldGenV2 TicketOp(s) belonging to a closed server.", dropped);
        }
    }

    @Unique
    private static ServerLevel unbound$extractLevel(Object op) {
        try {
            Method m = unbound$ticketOpLevel;
            if (m == null) {
                m = op.getClass().getDeclaredMethod("level");
                m.setAccessible(true);
                unbound$ticketOpLevel = m;
            }
            Object result = m.invoke(op);
            return result instanceof ServerLevel sl ? sl : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
