package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega.core.realm.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import static dev.modmind.unbound_mega.machine.Machines.Role.*;

public final class Anchors {
    static boolean isAnchor(Machines.Role role) { return role==MANTLE_DRILL_ANCHOR || role==RIFT_TAP_ANCHOR; }
    static boolean allowed(Level world, Machines.Role role) {
        if (!isAnchor(role) || world.dimension()==Level.OVERWORLD) return true;
        boolean drill = role==MANTLE_DRILL_ANCHOR;
        return world.dimension()==(drill ? Level.NETHER : Level.END)
                || dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.inDomain(world.dimension(),drill);
    }
    static MegastructureDef linked(Machines.Role role) {
        String type = role==MANTLE_DRILL_ANCHOR ? "mantle_drill" : "wormhole_tap";
        return ENGINE.definitions().stream().filter(def -> def.type().getPath().equals(type) && ENGINE.state().commissioned(def.id())).findFirst().orElse(null);
    }
    // Weak keys keep an unloaded world from being retained by an anchor.
    private static final java.util.Map<MachineEntity,ResourceLocation> locks = new java.util.WeakHashMap<>();
    static void lock(MachineEntity anchor,MegastructureDef def) {
        if (def==null) locks.remove(anchor);
        else locks.put(anchor,def.id());
        if (anchor.role == MANTLE_DRILL_ANCHOR && anchor.getLevel() instanceof ServerLevel sl && ENGINE.state() != null) {
            ENGINE.state().registerDrillAnchor(sl.dimension(), anchor.getBlockPos());
        }
    }
    static boolean locked(ServerLevel world,MegastructureDef def) {
        return locks.entrySet().stream().anyMatch(entry -> {
            var m=entry.getKey();
            return m!=null && !m.isRemoved() && def.id().equals(entry.getValue())
                    && m.getLevel() instanceof ServerLevel ground && ground.getServer()==world.getServer()
                    && ground.hasChunkAt(m.getBlockPos()) && ground.getBlockEntity(m.getBlockPos())==m;
        });
    }
    public static void pruneStaleAnchors(net.minecraft.server.MinecraftServer server) {
        if (ENGINE.state() == null) return;
        var ow = server.overworld();
        if (ow != null) {
            for (var pos : java.util.List.copyOf(ENGINE.state().overworldDrillAnchors())) {
                if (ow.hasChunkAt(pos) && !(ow.getBlockEntity(pos) instanceof MachineEntity m && m.role == MANTLE_DRILL_ANCHOR)) {
                    ENGINE.state().unregisterDrillAnchor(Level.OVERWORLD, pos);
                }
            }
        }
        var nether = server.getLevel(Level.NETHER);
        if (nether != null) {
            for (var pos : java.util.List.copyOf(ENGINE.state().netherDrillAnchors())) {
                if (nether.hasChunkAt(pos) && !(nether.getBlockEntity(pos) instanceof MachineEntity m && m.role == MANTLE_DRILL_ANCHOR)) {
                    ENGINE.state().unregisterDrillAnchor(Level.NETHER, pos);
                }
            }
        }
    }
    static boolean pull(ServerLevel world, MachineEntity anchor) {
        var def = anchor.project();
        var orbit = world.getServer().getLevel(OrbitalZones.DIMENSION);
        if (def==null || orbit==null || ENGINE.state().view(def.id()).currentStage()<def.stages().size()) return false;
        var pos = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def).harvesterCorePos(OrbitalZones.center(def));
        if (pos == null || !orbit.hasChunkAt(pos) || !(orbit.getBlockEntity(pos) instanceof MachineEntity core) || core.role!=ORBITAL_HARVESTER_CORE) return false;
        boolean moved=false;
        for (int slot=0; slot<core.buffers.getSlots(); slot++) {
            var stack = core.buffers.extractItem(slot,64,true);
            if (!stack.isEmpty() && anchor.buffers.offer(stack)) {
                core.buffers.extractItem(slot,stack.getCount(),false);
                moved=true;
            }
        }
        if (moved) anchor.pulse();
        return moved;
    }
}
