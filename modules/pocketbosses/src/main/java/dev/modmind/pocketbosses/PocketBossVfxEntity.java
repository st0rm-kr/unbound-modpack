package dev.modmind.pocketbosses;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A stationary, visual-only snapshot. Vanilla's spawn packet carries the double-precision origin. */
public final class PocketBossVfxEntity extends Entity {
    private static final Signature[] STYLES = Signature.values();
    private static final EntityDataAccessor<Integer> STYLE = field(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> TARGET = field(EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DURATION = field(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> OWNER_YAW = field(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OWNER_PITCH = field(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> EYE_HEIGHT = field(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GROUND_DROP = field(EntityDataSerializers.FLOAT);

    private static <T> EntityDataAccessor<T> field(EntityDataSerializer<T> type) {
        return SynchedEntityData.defineId(PocketBossVfxEntity.class,type);
    }

    public PocketBossVfxEntity(EntityType<? extends PocketBossVfxEntity> type, Level level) {
        super(type,level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(STYLE,0).define(TARGET,new Vector3f()).define(DURATION,32)
            .define(OWNER_YAW,0f).define(OWNER_PITCH,0f).define(EYE_HEIGHT,1.62f).define(GROUND_DROP,0f);
    }

    static void spawn(ServerLevel level, Signature style, SkillPath path, float yaw, float pitch,
                      float height, float drop) {
        var fx = new PocketBossVfxEntity(ModMindEntry.SKILL_VFX.get(),level);
        fx.setPos(path.origin());
        fx.entityData.set(STYLE,style.ordinal());
        fx.entityData.set(TARGET,path.end().subtract(path.origin()).toVector3f());
        fx.entityData.set(DURATION,VfxProfile.of(style).duration());
        fx.entityData.set(OWNER_YAW,yaw);
        fx.entityData.set(OWNER_PITCH,pitch);
        fx.entityData.set(EYE_HEIGHT,height);
        fx.entityData.set(GROUND_DROP,drop);
        level.addFreshEntity(fx);
    }

    public Signature style() { return STYLES[entityData.get(STYLE)]; }
    public int duration() { return entityData.get(DURATION); }
    public float castHeight() { return entityData.get(EYE_HEIGHT); }
    public float groundDrop() { return entityData.get(GROUND_DROP); }
    public SkillPath localPath() {
        var aim = calculateViewVector(entityData.get(OWNER_PITCH),entityData.get(OWNER_YAW));
        return SkillPath.of(Vec3.ZERO,new Vec3(entityData.get(TARGET)),aim);
    }

    @Override public void tick() {
        // No movement, fire, fluid or portal processing. The server owns removal for all trackers.
        if (!level().isClientSide && tickCount>=duration()) discard();
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance<=96*96; }
    @Override public AABB getBoundingBoxForCulling() {
        return new AABB(position(),position().add(localPath().end())).inflate(16);
    }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
