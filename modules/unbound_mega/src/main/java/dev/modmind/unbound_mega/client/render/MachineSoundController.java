package dev.modmind.unbound_mega.client.render;

import dev.modmind.unbound_mega.core.sound.MegaSounds;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import dev.modmind.unbound_mega.machine.MachineEntity;
import dev.modmind.unbound_mega.machine.Machines;
import dev.modmind.unbound_mega.orbit.Station;
import dev.modmind.unbound_mega.orbit.Surface;
import java.util.EnumMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side spatially attenuated ambient sound controller for all Unbound Mega machines,
 * surface pylons, and cross-dimension planetary mantle drill columns.
 * Elevates sound origins into unobstructed open air above multiblock hitboxes so Sound Physics Remastered
 * never muffles them behind solid proxy blocks.
 */
final class MachineSoundController {
    private enum Channel {
        DYSON_BEAM(56, 30.0, 0.28f, 0.92f, 4.6),
        MASS_CHARGE(44, 24.0, 0.40f, 1.00f, 3.4),
        MANTLE_DRILL(36, 44.0, 0.72f, 0.92f, 4.4),
        RIFT_TAP(42, 38.0, 0.62f, 0.95f, 4.4),
        STELLAR_FORGE(44, 34.0, 0.56f, 0.92f, 3.0),
        HARVESTER_CORE(46, 28.0, 0.42f, 0.96f, 2.6),
        STRESS_TURBINE(50, 22.0, 0.24f, 0.94f, 2.5),
        PYLON_FIELD(64, 20.0, 0.22f, 0.98f, 2.4);

        final int period;
        final double range;
        final float volume;
        final float pitch;
        final double yLift;

        Channel(int period, double range, float volume, float pitch, double yLift) {
            this.period = period;
            this.range = range;
            this.volume = volume;
            this.pitch = pitch;
            this.yLift = yLift;
        }
    }

    private static final EnumMap<Channel, Long> LAST_PLAYED = new EnumMap<>(Channel.class);
    private static int scanCooldown;

    private MachineSoundController() {}

    static void clear() {
        LAST_PLAYED.clear();
        scanCooldown = 0;
    }

    static void tick(Minecraft game) {
        if (game.isPaused() || game.level == null || game.player == null) return;
        if (++scanCooldown < 6) return;
        scanCooldown = 0;

        var level = game.level;
        long now = level.getGameTime();
        Vec3 cam = game.player.position();
        EnumMap<Channel, Vec3> nearestPos = new EnumMap<>(Channel.class);
        EnumMap<Channel, Double> nearestDist = new EnumMap<>(Channel.class);

        int cx0 = game.player.chunkPosition().x;
        int cz0 = game.player.chunkPosition().z;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                var chunk = level.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                if (chunk == null) continue;
                for (var be : chunk.getBlockEntities().values()) {
                    Channel ch = classify(be);
                    if (ch == null) continue;
                    BlockPos bp = be.getBlockPos();
                    // Elevate origin into open air above solid multiblock frames so Sound Physics never occludes it!
                    Vec3 p = new Vec3(bp.getX() + 0.5, bp.getY() + ch.yLift, bp.getZ() + 0.5);
                    double d2 = p.distanceToSqr(cam);
                    if (d2 > ch.range * ch.range) continue;
                    if (!nearestDist.containsKey(ch) || d2 < nearestDist.get(ch)) {
                        nearestDist.put(ch, d2);
                        nearestPos.put(ch, p);
                    }
                }
            }
        }

        // Cross-dimension Mantle Drill columns (Overworld <-> Nether)
        if ((level.dimension() == Level.NETHER || level.dimension() == Level.OVERWORLD)
                && TravelNetwork.view.getBoolean("drill") && TravelNetwork.view.contains("drillSites")) {
            var sites = TravelNetwork.view.getList("drillSites", Tag.TAG_COMPOUND);
            for (int i = 0; i < sites.size(); i++) {
                var site = sites.getCompound(i);
                double sx = site.getInt("x") + 0.5;
                double sz = site.getInt("z") + 0.5;
                double sy = Math.clamp(cam.y + 1.5, 16.0, 160.0);
                Vec3 p = new Vec3(sx, sy, sz);
                double d2 = p.distanceToSqr(cam);
                double maxR = Channel.MANTLE_DRILL.range;
                if (d2 <= maxR * maxR && (!nearestDist.containsKey(Channel.MANTLE_DRILL) || d2 < nearestDist.get(Channel.MANTLE_DRILL))) {
                    nearestDist.put(Channel.MANTLE_DRILL, d2);
                    nearestPos.put(Channel.MANTLE_DRILL, p);
                }
            }
        }

        for (var entry : nearestPos.entrySet()) {
            Channel ch = entry.getKey();
            long prev = LAST_PLAYED.getOrDefault(ch, -1000L);
            if (now - prev < ch.period) continue;
            LAST_PLAYED.put(ch, now);
            Vec3 p = entry.getValue();
            float jitter = 0.96f + level.random.nextFloat() * 0.08f;
            level.playLocalSound(p.x, p.y, p.z, soundFor(ch), SoundSource.BLOCKS,
                    ch.volume, ch.pitch * jitter, false);
        }
    }

    private static Channel classify(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be instanceof MachineEntity m) {
            Machines.Role role = m.role();
            if (role == Machines.Role.COMMAND_HOLOTABLE) return Channel.PYLON_FIELD;
            if (!m.active()) return null;
            return switch (role) {
                case STELLAR_RAY_RECEIVER -> Channel.DYSON_BEAM;
                case MASS_LAUNCHER -> Channel.MASS_CHARGE;
                case MANTLE_DRILL_ANCHOR -> Channel.MANTLE_DRILL;
                case RIFT_TAP_ANCHOR -> Channel.RIFT_TAP;
                case STELLAR_FORGE_CORE -> Channel.STELLAR_FORGE;
                case ORBITAL_HARVESTER_CORE -> Channel.HARVESTER_CORE;
                default -> null;
            };
        }
        if (be instanceof Station st) {
            var state = st.getBlockState();
            if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) return null;
            var block = state.getBlock();
            if (block instanceof Surface s) {
                return s.kind == Surface.Kind.ORBITAL_STRESS_TURBINE ? Channel.STRESS_TURBINE : Channel.PYLON_FIELD;
            }
        }
        if (be.getBlockState().getBlock().getDescriptionId().contains("orbital_stress_turbine")) {
            if (be instanceof dev.modmind.unbound_mega.compat.create.Turbine.Rotor rotor) {
                return rotor.isRunning() ? Channel.STRESS_TURBINE : null;
            }
            return null;
        }
        return null;
    }

    private static SoundEvent soundFor(Channel ch) {
        return switch (ch) {
            case DYSON_BEAM -> MegaSounds.DYSON_BEAM_HUM.get();
            case MASS_CHARGE -> MegaSounds.MASS_LAUNCHER_CHARGE.get();
            case MANTLE_DRILL -> MegaSounds.MANTLE_DRILL_RUMBLE.get();
            case RIFT_TAP -> MegaSounds.RIFT_TAP_PULSE.get();
            case STELLAR_FORGE -> MegaSounds.STELLAR_FORGE_HUM.get();
            case HARVESTER_CORE -> MegaSounds.HARVESTER_CORE_HUM.get();
            case STRESS_TURBINE -> MegaSounds.STRESS_TURBINE_HUM.get();
            case PYLON_FIELD -> MegaSounds.PYLON_FIELD_HUM.get();
        };
    }
}
