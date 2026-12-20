package dev.modmind.unbound_mega.orbit;

import static dev.modmind.unbound_mega.orbit.Surface.Kind.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.level.ExplosionEvent;

public final class Station extends BlockEntity {
    private static final Set<Station> fields = Collections.newSetFromMap(new WeakHashMap<>());
    public final Surface.Kind kind;
    final Cell cell = new Cell(this::setChanged);
    public boolean visible = true;
    String label = "global";
    private boolean active;
    public Station(BlockPos pos,BlockState state) {
        super(Surface.type.get(),pos,state);
        kind = ((Surface)state.getBlock()).kind;
        if (kind == WARP_BEACON) label = "信标 " + pos.toShortString();
    }
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel world && kind.cost == 0) index(world);
    }
    private void index(ServerLevel world) {
        GlobalSupplyNetwork.get(world).register(new GlobalSupplyNetwork.Entry(GlobalPos.of(world.dimension(),worldPosition),label,kind == WARP_BEACON));
    }
    void configure(ServerLevel world,String text) {
        if (kind.cost != 0 || text.isBlank() || text.length() > 48 || text.chars().anyMatch(Character::isISOControl)) return;
        label = text.strip();
        index(world);
        setChanged();
    }
    void use(ServerPlayer player) {
        if (kind.cost == 0) Caller.config(player,this);
        else if (kind == SHIELD_DOME_PYLON || kind == ANTIGRAV_PYLON) {
            visible = !visible;
            setChanged();
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
            String name = kind == SHIELD_DOME_PYLON ? "能量护盾" : "反重力力场边界";
            player.displayClientMessage(Component.literal(name + (visible ? "：已显示" : "：已隐藏")
                    + " · " + cell.getEnergyStored() + " FE / " + kind.cost + " FE/t"), true);
        } else player.displayClientMessage(Component.literal(cell.getEnergyStored()+" FE / "+kind.cost+" FE/t"),true);
    }
    public void setRemoved() {
        if (level instanceof ServerLevel) fields.remove(this);
        super.setRemoved();
    }
    void tick(ServerLevel world) {
        if (kind.cost == 0) return;
        active = kind != ORBITAL_STRESS_TURBINE && cell.pay(kind.cost, false);
        if (active != getBlockState().getValue(BlockStateProperties.LIT))
            world.setBlock(worldPosition,getBlockState().setValue(BlockStateProperties.LIT,active),2);
        if (kind == ANTIGRAV_PYLON || kind == SHIELD_DOME_PYLON) fields.add(this);
        if (!active) return;
        long time = world.getGameTime();
        if (kind == SHIELD_DOME_PYLON) repel(world);
        if (kind == MINI_SUN_LAMP && time % 5 == 0) grow(world);
        if (kind == SHIP_SERVICE_PYLON && time % 10 == 0) dev.modmind.unbound_mega.compat.unbound.Dock.service(world,worldPosition);
    }
    public static boolean covers(ServerLevel world,Vec3 point,Surface.Kind kind) {
        return fields.stream().anyMatch(station -> station.active && !station.isRemoved() && station.level == world && station.kind == kind
                && world.shouldTickBlocksAt(station.worldPosition) && inside(point.distanceToSqr(station.worldPosition.getCenter())));
    }
    public static boolean inside(double squared) { return squared <= 48*48; }
    static void explosion(ExplosionEvent.Start event) {
        if (event.getLevel() instanceof ServerLevel world && covers(world,event.getExplosion().center(),SHIELD_DOME_PYLON)) event.setCanceled(true);
    }
    static void detonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel world)) return;
        if (covers(world,event.getExplosion().center(),SHIELD_DOME_PYLON)) {
            event.getAffectedBlocks().clear();
            event.getAffectedEntities().clear();
        } else {
            event.getAffectedBlocks().removeIf(pos -> covers(world,pos.getCenter(),SHIELD_DOME_PYLON));
            event.getAffectedEntities().removeIf(entity -> covers(world,entity.position(),SHIELD_DOME_PYLON));
        }
    }
    public static boolean repel(double squared,double dot) { return squared >= 44*44 && squared <= 52*52 && dot < .25; }

    private static boolean isHostileEntity(net.minecraft.world.entity.Entity e) {
        if (e instanceof net.minecraft.world.entity.player.Player) return false;
        if (e instanceof Enemy) return true;
        if (e instanceof net.minecraft.world.entity.Mob mob) {
            if (mob.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER) return true;
            if (mob.getTarget() instanceof net.minecraft.world.entity.player.Player) return true;
        }
        return false;
    }

    private void repel(ServerLevel world) {
        Vec3 center = worldPosition.getCenter();
        for (var entity : world.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(worldPosition).inflate(53),
                target -> !(target instanceof net.minecraft.world.entity.player.Player))) {
            Vec3 offset = entity.position().subtract(center);
            double dist2 = offset.lengthSqr();
            if (dist2 > 52.0 * 52.0) continue;

            // Vaporize hostile projectiles immediately on dome contact or anywhere inside!
            if (entity instanceof Projectile shot && (shot.getOwner() == null || !(shot.getOwner() instanceof net.minecraft.world.entity.player.Player))) {
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY(), entity.getZ(), 10, 0.18, 0.18, 0.18, 0.12);
                shot.discard();
                continue;
            }
            if (!isHostileEntity(entity)) continue;

            // Neutralize Creeper swelling immediately so Creepers can never detonate inside the dome!
            if (entity instanceof net.minecraft.world.entity.monster.Creeper creeper) {
                creeper.setSwellDir(-1);
            }
            if (entity instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() instanceof net.minecraft.world.entity.player.Player) {
                mob.setTarget(null);
            }

            // Expel ALL hostile mobs & knockback-immune Bosses cleanly outside r = 53.5 blocks!
            Vec3 horiz = new Vec3(offset.x, 0, offset.z);
            Vec3 normal = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : new Vec3(1, 0, 0);
            if (dist2 < 47.5 * 47.5) {
                Vec3 dest = center.add(normal.scale(53.5));
                double safeY = Math.max(entity.getY(),
                        world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                (int)Math.floor(dest.x), (int)Math.floor(dest.z)) + 0.5);
                entity.setPos(dest.x, safeY, dest.z);
                entity.setDeltaMovement(normal.scale(0.85).add(0, 0.25, 0));
                entity.hurtMarked = true;
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, dest.x, safeY + 1.0, dest.z, 12, 0.4, 0.6, 0.4, 0.15);
            } else {
                double speed = entity.getDeltaMovement().dot(normal);
                if (speed < 0.45) {
                    entity.setDeltaMovement(entity.getDeltaMovement().add(normal.scale(0.75 - speed)).add(0, 0.20, 0));
                    entity.hurtMarked = true;
                }
            }
        }
    }

    static void blockSpawn(net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck event) {
        if (!(event.getLevel() instanceof ServerLevel world)) return;
        var entity = event.getEntity();
        if (entity instanceof Enemy || entity.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER) {
            var dim = world.dimension();
            if (dim == dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION
                    || dim == dev.modmind.unbound_mega.core.realm.OrbitalZones.DIMENSION) {
                var spawnType = event.getSpawnType();
                if (spawnType == net.minecraft.world.entity.MobSpawnType.NATURAL
                        || spawnType == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION
                        || spawnType == net.minecraft.world.entity.MobSpawnType.PATROL
                        || spawnType == net.minecraft.world.entity.MobSpawnType.REINFORCEMENT
                        || spawnType == net.minecraft.world.entity.MobSpawnType.EVENT
                        || spawnType == net.minecraft.world.entity.MobSpawnType.STRUCTURE) {
                    event.setResult(net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result.FAIL);
                    return;
                }
            }
            if (covers(world, new Vec3(event.getX(), event.getY(), event.getZ()), SHIELD_DOME_PYLON)) {
                event.setResult(net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        }
    }

    private static boolean shouldShieldBlockDamage(ServerLevel world, net.minecraft.world.entity.player.Player p, net.minecraft.world.damagesource.DamageSource src) {
        if (!covers(world, p.position(), SHIELD_DOME_PYLON)) return false;
        if (src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || src.is(net.minecraft.world.damagesource.DamageTypes.STARVE)
                || src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) return false;
        // Block ALL hostile mobs, Bosses, projectiles, explosions, magic/wither/sonic/lightning/fire attacks inside the dome!
        if (src.getEntity() instanceof net.minecraft.world.entity.player.Player && src.getEntity() != p) return false;
        return src.getEntity() != null || src.getDirectEntity() != null
                || src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                || src.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)
                || src.is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING)
                || src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)
                || src.is(net.minecraft.tags.DamageTypeTags.WITCH_RESISTANT_TO);
    }

    static void protectDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player p
                && p.level() instanceof ServerLevel world
                && shouldShieldBlockDamage(world, p, event.getSource())) {
            event.setCanceled(true);
        }
    }

    static void protectDamagePre(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player p
                && p.level() instanceof ServerLevel world
                && shouldShieldBlockDamage(world, p, event.getSource())) {
            event.setNewDamage(0f);
        }
    }

    static void protectEffects(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player p
                && p.level() instanceof ServerLevel world
                && event.getEffectInstance().getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL
                && covers(world, p.position(), SHIELD_DOME_PYLON)) {
            event.setResult(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    static void blockGriefing(net.neoforged.neoforge.event.entity.EntityMobGriefingEvent event) {
        var entity = event.getEntity();
        if (entity != null && !(entity instanceof net.minecraft.world.entity.player.Player)
                && entity.level() instanceof ServerLevel world) {
            boolean nearShield = fields.stream().anyMatch(st -> st.active && !st.isRemoved()
                    && st.level == world && st.kind == SHIELD_DOME_PYLON
                    && entity.position().distanceToSqr(st.worldPosition.getCenter()) <= 58.0 * 58.0);
            if (nearShield) event.setCanGrief(false);
        }
    }
    public static boolean cropArea(int dx,int dy,int dz) { return dx*dx+dz*dz <= 24*24 && dy >= -8 && dy <= 12; }
    private void grow(ServerLevel world) {
        var random = world.random;
        world.sendParticles(ParticleTypes.FLAME,worldPosition.getX()+.5,worldPosition.getY()+1.65,worldPosition.getZ()+.5,6,.25,.25,.25,.01);
        for (int attempt=0; attempt<923; attempt++) {
            int dx=random.nextInt(49)-24, dy=random.nextInt(21)-8, dz=random.nextInt(49)-24;
            if (!cropArea(dx,dy,dz)) continue;
            var pos=worldPosition.offset(dx,dy,dz);
            if (!world.hasChunkAt(pos)) continue;
            var state=world.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock plant && !(state.getBlock() instanceof GrassBlock)
                    && plant.isValidBonemealTarget(world,pos,state)) {
                if (world.getRawBrightness(pos,0)<9 || !state.isRandomlyTicking()) {
                    if (random.nextInt(8)==0) plant.performBonemeal(world,random,pos,state);
                }
                else if (state.isRandomlyTicking()) state.randomTick(world,pos,random);
            } else if (state.isRandomlyTicking() && (state.getBlock() instanceof BushBlock || state.is(net.minecraft.tags.BlockTags.CROPS)))
                state.randomTick(world,pos,random);
        }
    }
    public CompoundTag getUpdateTag(HolderLookup.Provider lookup) { return saveWithoutMetadata(lookup); }
    public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup) {
        super.saveAdditional(tag,lookup);
        tag.putInt("charge",cell.getEnergyStored());
        tag.putBoolean("hidden",!visible);
        tag.putString("label",label);
    }
    protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup) {
        super.loadAdditional(tag,lookup);
        cell.restore(tag.getInt("charge"));
        visible=!tag.getBoolean("hidden");
        if (tag.contains("label")) label=tag.getString("label");
    }
}
