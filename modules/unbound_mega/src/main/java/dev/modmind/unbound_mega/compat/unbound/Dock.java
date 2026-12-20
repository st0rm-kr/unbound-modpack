package dev.modmind.unbound_mega.compat.unbound;

import me.moltea.unbound.api.space.Ships;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

public final class Dock {
    private static EntityDataAccessor<Float> fuel;
    private static java.lang.reflect.Method landed,repair;
    private static boolean unsupported;
    @SuppressWarnings("unchecked")
    public static void service(ServerLevel world,BlockPos pos) {
        if (unsupported) return;
        for (var ship : world.getEntitiesOfClass(Entity.class,new AABB(pos).inflate(16),Ships::is)) {
            if (ship.distanceToSqr(pos.getCenter()) > 256 || Ships.inSpace(ship)) continue;
            try {
                if (fuel == null) {
                    var type = Class.forName("me.moltea.unbound.space.ShipEntity");
                    landed = type.getMethod("landed");
                    repair = type.getMethod("setHull",float.class);
                    var field = type.getDeclaredField("FUEL");
                    field.setAccessible(true);
                    fuel = (EntityDataAccessor<Float>)field.get(null);
                }
                if (!(boolean)landed.invoke(ship) || Ships.hull(ship)>=Ships.maxHull(ship) && Ships.fuel(ship)>=Ships.tank(ship)) continue;
                repair.invoke(ship,Ships.maxHull(ship));
                ship.getEntityData().set(fuel,Ships.tank(ship));
                for (int step=0;step<40;step++) {
                    var point=pos.getCenter().lerp(ship.getBoundingBox().getCenter(),step/40.0);
                    world.sendParticles(step%4==0 ? ParticleTypes.FLAME : ParticleTypes.ELECTRIC_SPARK,point.x,point.y,point.z,1,0,0,0,0);
                }
            } catch (ReflectiveOperationException | RuntimeException failure) {
                unsupported=true;
                com.mojang.logging.LogUtils.getLogger().warn("Ship service unavailable",failure);
                return;
            }
        }
    }
}
