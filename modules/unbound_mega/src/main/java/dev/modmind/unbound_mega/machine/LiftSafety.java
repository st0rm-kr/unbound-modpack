package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega.core.realm.OrbitalZoneBuilder;
import dev.modmind.unbound_mega.core.travel.LiftRide;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class LiftSafety {
    private static final String KEY = "unbound_mega:lift_floor";

    static void install() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) check(p,true);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && marked(p)) {
                var base = BlockPos.of(p.getPersistentData().getLong(KEY));
                if (p.level().getBlockEntity(base) instanceof MachineEntity m) m.disembark(p);
                // Leave the saved marker intact until login, even if the controller unloads first.
                p.fallDistance = 0;
            }
        });
        bus.addListener((PlayerTickEvent.Pre e) -> {
            if (e.getEntity() instanceof ServerPlayer p && marked(p)) check(p,false);
        });
        bus.addListener((LivingFallEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && marked(p)) e.setCanceled(true);
        });
    }

    static boolean marked(ServerPlayer p) { return p.getPersistentData().contains(KEY); }
    static void mark(ServerPlayer p, BlockPos base) { p.getPersistentData().putLong(KEY,base.asLong()); }

    private static void check(ServerPlayer p, boolean login) {
        if (!marked(p)) return;
        var base = BlockPos.of(p.getPersistentData().getLong(KEY));
        boolean tracked = p.level().getBlockEntity(base) instanceof MachineEntity m && m.carrying(p);
        if (LiftRide.needsRescue(true,tracked,login)) rescue(p,base);
        else p.fallDistance = 0;
    }

    static void finish(ServerPlayer p) {
        p.fallDistance = 0;
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.hurtMarked = true;
        p.getPersistentData().remove(KEY);
    }

    static void rescue(ServerPlayer p, BlockPos base) {
        if (p.getVehicle() instanceof ElevatorCabinEntity) p.stopRiding();
        var world = p.serverLevel();
        finish(p);
        TravelNetwork.cancel(p);
        if (!p.isAlive()) return;
        var feet = MachineEntity.safeOutside(world,base,world.dimension()==dev.modmind.unbound_mega.core.realm.OrbitalZones.DIMENSION
                ? Machines.Role.SPACE_ELEVATOR_TERMINAL : Machines.Role.SPACE_ELEVATOR_BASE);
        if (TravelNetwork.safe(world,feet)) OrbitalZoneBuilder.move(p,world,feet);
        else spawn(p);
    }

    static void spawn(ServerPlayer p) {
        var home = p.server.overworld();
        var spawn = home.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,home.getSharedSpawnPos());
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,400));
        OrbitalZoneBuilder.move(p,home,spawn.above());
    }
}
