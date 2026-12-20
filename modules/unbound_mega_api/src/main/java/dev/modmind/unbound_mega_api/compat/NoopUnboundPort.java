package dev.modmind.unbound_mega_api.compat;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Stateless fallback. May be subclassed to override only the calls needed by a test. */
public class NoopUnboundPort implements UnboundPort {
    @Override public Optional<CelestialBodyInfo> findBody(ResourceLocation bodyId) { return Optional.empty(); }
    @Override public Optional<CelestialBodyInfo> findBodyByDimension(ResourceKey<Level> dimension) { return Optional.empty(); }
    @Override public List<CelestialBodyInfo> allBodies() { return List.of(); }
    @Override public boolean isSpaceDimension(ResourceKey<Level> dimension) { return false; }

    @Override public boolean hasPlayerUnlocked(ServerPlayer player, UnlockCondition condition) { return false; }
    @Override public void onAnyPlayerBodyReached(BiConsumer<ServerPlayer, ResourceLocation> listener) {}
    @Override public void onAnyPlayerLanded(BiConsumer<ServerPlayer, ResourceKey<Level>> listener) {}

    @Override public Optional<PilotedShipInfo> getPilotedShipInSpace(ServerPlayer player) { return Optional.empty(); }
    @Override public boolean dockShipToZone(ServerPlayer player, Entity ship, ResourceLocation megaId) { return false; }
    @Override public boolean undockShipToSpace(ServerPlayer player, ResourceLocation megaId) { return false; }

    @Override public void registerGravityZone(ResourceKey<Level> orbitalDim, Vec3 center, double radius, float gravity) {}
    @Override public void maintainPressurizedSphere(ServerLevel level, BlockPos corePos, Vec3 center, double radius) {}
    @Override public void releasePressurizedSphere(ServerLevel level, BlockPos corePos) {}
    @Override public void showClientNotice(Component message, NoticeLevel level) {}
}
