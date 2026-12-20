package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega.core.travel.LiftRide;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ElevatorCabinEntity extends Entity {
    private static final EntityDataAccessor<Integer> FLOOR = SynchedEntityData.defineId(ElevatorCabinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(ElevatorCabinEntity.class, EntityDataSerializers.LONG);

    public ElevatorCabinEntity(EntityType<? extends ElevatorCabinEntity> type, Level level) {
        super(type,level);
        noPhysics=true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    static boolean rift(Level world) {
        return world.dimension()==Level.END || dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.inDomain(world.dimension(),false);
    }

    private double position(double floor,long elapsed,boolean up) {
        double y=LiftRide.position(floor,elapsed,up);
        return up && rift(level()) ? floor+(y-floor)*61/LiftRide.RISE : y;
    }

    void depart(net.minecraft.core.BlockPos origin, boolean ascending) {
        entityData.set(FLOOR,origin.getY()+1);
        entityData.set(START,(level().getGameTime()+1)*(ascending?1:-1));
        setPos(origin.getX()+.5,origin.getY()+1,origin.getZ()+.5);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLOOR,0).define(START,0L);
    }
    @Override protected void readAdditionalSaveData(CompoundTag data) {}
    @Override protected void addAdditionalSaveData(CompoundTag data) {}
    @Override protected boolean canAddPassenger(Entity passenger) { return getPassengers().size()<9; }
    @Override public boolean shouldRiderSit() { return false; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat=getPassengers().size()==1?4:getPassengers().indexOf(passenger);
        return new Vec3((seat%3-1)*.63,.35,(seat/3-1)*.63);
    }
    @Override public void lerpTo(double east,double height,double south,float yaw,float pitch,int steps) {}
    @Override public void tick() {
        super.tick();
        long start=entityData.get(START);
        if (start==0) return;
        long elapsed=level().getGameTime()+1-Math.abs(start);
        if (!level().isClientSide && (!isVehicle() || elapsed>LiftRide.DURATION+5)) {
            discard();
            return;
        }
        double floor=entityData.get(FLOOR);
        yOld=yo=position(floor,elapsed-1,start>0);
        setPos(getX(),position(floor,elapsed,start>0),getZ());
        setDeltaMovement(Vec3.ZERO);
    }
}
