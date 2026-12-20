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

/** Implemented by the engine adapter. No game or third-party initialization is required to inject a port. */
public interface UnboundPort {
    Optional<CelestialBodyInfo> findBody(ResourceLocation bodyId);
    Optional<CelestialBodyInfo> findBodyByDimension(ResourceKey<Level> dimension);
    List<CelestialBodyInfo> allBodies();
    boolean isSpaceDimension(ResourceKey<Level> dimension);

    /** Includes synthetic depths and rift domains when supported by the adapter. */
    default List<StarSystemInfo> listStarSystems() { return List.of(); }

    /** Includes undiscovered targets. */
    default List<CelestialTarget> listAllTargets() { return List.of(); }

    /** Telescope adapters treat Earth as discovered even before the first observation. */
    default boolean isTargetDiscovered(ServerPlayer player, ResourceLocation targetId) { return false; }

    /** Reports discoveries by any player, including vent and rift discoveries. */
    default void onAnyPlayerTargetDiscovered(BiConsumer<ServerPlayer, ResourceLocation> listener) {}

    boolean hasPlayerUnlocked(ServerPlayer player, UnlockCondition condition);
    void onAnyPlayerBodyReached(BiConsumer<ServerPlayer, ResourceLocation> listener);
    void onAnyPlayerLanded(BiConsumer<ServerPlayer, ResourceKey<Level>> listener);

    Optional<PilotedShipInfo> getPilotedShipInSpace(ServerPlayer player);
    boolean dockShipToZone(ServerPlayer player, Entity ship, ResourceLocation megaId);
    boolean undockShipToSpace(ServerPlayer player, ResourceLocation megaId);

    void registerGravityZone(ResourceKey<Level> orbitalDim, Vec3 center, double radius, float gravity);
    void maintainPressurizedSphere(ServerLevel level, BlockPos corePos, Vec3 center, double radius);
    void releasePressurizedSphere(ServerLevel level, BlockPos corePos);

    void showClientNotice(Component message, NoticeLevel level);
}
