package dev.modmind.unbound_equipment;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import static dev.modmind.unbound_equipment.ModMindEntry.id;

/**
 * Causality-level protection and 5-stage annihilation engine for the full 4-piece Unbound Power Armor.
 * Blocks ALL damage, /kill, direct setHealth/DATA_HEALTH zeroing, die/kill/remove bypasses,
 * NaN/Infinity save-corruption teleports/velocities, and inventory wipes until the player removes the armor.
 * Direct hits bypass Creative invulnerability, DamageCap/DpsCap, phase-locks, and overridden hurt/setHealth/die/remove.
 */
public final class GodGuard {
    public static final ResourceKey<DamageType> STRIKE = ResourceKey.create(Registries.DAMAGE_TYPE, id("annihilation"));
    public static final ThreadLocal<Boolean> FORCE_KILLING = ThreadLocal.withInitial(() -> false);

    private GodGuard() {}

    public static boolean isProtected(Object entity) {
        if (!(entity instanceof Player p)) return false;
        try {
            return Modules.full(p);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isCorruptCoord(double x, double y, double z) {
        return !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || Math.abs(x) > 29_999_000.0 || Math.abs(z) > 29_999_000.0
                || y < -512.0 || y > 32_000.0;
    }

    public static boolean isCorruptVelocity(Vec3 v) {
        if (v == null) return false;
        return !Double.isFinite(v.x) || !Double.isFinite(v.y) || !Double.isFinite(v.z)
                || v.lengthSqr() > 400.0;
    }

    /**
     * 5-Stage Causality Annihilation:
     * Resolves multi-part Boss entities, pierces Creative Mode & all DamageCaps/phase-locks/health-locks,
     * preserves full player kill credit & Boss loot drops, and erases stubborn unkillable entities cleanly.
     */
    public static void annihilate(ServerPlayer attacker, Entity rawTarget) {
        if (attacker == null || rawTarget == null || attacker.isSpectator() || !Modules.full(attacker)) return;
        Entity resolved = rawTarget;
        while (resolved instanceof PartEntity<?> part && part.getParent() != null) {
            resolved = part.getParent();
        }
        final Entity targetEntity = resolved;
        if (targetEntity == attacker) return;
        if (targetEntity instanceof Player victim && Modules.full(victim)) {
            // Unstoppable force meets full Unbound Armor: respect total protection.
            return;
        }
        var level = attacker.serverLevel();
        if (targetEntity.level() != level) return;
        var center = targetEntity.position();
        var source = attacker.damageSources().source(STRIKE, attacker);

        FORCE_KILLING.set(true);
        try {
            if (targetEntity instanceof LivingEntity living) {
                executeLivingAnnihilation(level, attacker, living, source);
            } else {
                // Non-living boss crystals / shields / anchor entities
                targetEntity.hurt(source, 1.0e9f);
                if (!targetEntity.isRemoved()) targetEntity.kill();
                if (!targetEntity.isRemoved()) targetEntity.remove(Entity.RemovalReason.KILLED);
            }

            // Stage 5: 8-block Golden Singularity Shockwave vaporizing nearby hostile mobs/minions (never teammates!)
            double waveR = 8.0;
            for (var mob : level.getEntitiesOfClass(LivingEntity.class, targetEntity.getBoundingBox().inflate(waveR),
                    e -> e != targetEntity && e instanceof Enemy && !(e instanceof Player) && e.isAlive()
                            && e.distanceToSqr(center) <= waveR * waveR)) {
                executeLivingAnnihilation(level, attacker, mob, source);
            }
        } finally {
            FORCE_KILLING.set(false);
        }

        // Star-Shatter One-Punch VFX & SFX
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI / 18.0;
            level.sendParticles(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                    center.x + Math.cos(angle) * 3.8, center.y + 0.8, center.z + Math.sin(angle) * 3.8,
                    2, 0.25, 0.5, 0.25, 0.14);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1.0, center.z, 42, 1.1, 1.0, 1.1, 0.45);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 1.0, center.z, 1, 0, 0, 0, 0);
        level.playSound(null, targetEntity.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.15f, 1.15f);
        level.playSound(null, targetEntity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.6f);
    }

    private static void executeLivingAnnihilation(ServerLevel level, ServerPlayer attacker, LivingEntity target, DamageSource source) {
        if (target.isRemoved()) return;

        // Stage 1: Full player kill attribution + 7-tag piercing colossal finite hit
        target.setLastHurtByPlayer(attacker);
        target.setLastHurtByMob(attacker);
        target.invulnerableTime = 0;
        target.setAbsorptionAmount(0f);
        float punchDamage = Math.max(1.0e8f, Math.min(Float.MAX_VALUE * 0.25f, target.getMaxHealth() * 100.0f));
        try {
            target.hurt(source, punchDamage);
        } catch (Throwable ignored) {}

        // Stage 2: Bypass overridden hurt() / setHealth() / Creative invulnerability via direct SynchedEntityData write!
        if (target.isAlive() || target.getHealth() > 0f) {
            target.invulnerableTime = 0;
            target.setAbsorptionAmount(0f);
            if (target instanceof GodTarget gt) {
                try {
                    gt.unbound_forceZeroHealth();
                } catch (Throwable ignored) {}
            }
            try {
                target.setHealth(0.0f);
            } catch (Throwable ignored) {}
            try {
                target.die(source);
            } catch (Throwable ignored) {}
        }

        // Stage 3 & 4: If a stubborn Boss (Wither Storm / Executor Dragon / Witherzilla) overrode die() or locked survival,
        // force standard loot drop & hard-erase entity + all PartEntity subparts!
        if (!(target instanceof Player) && (!target.isDeadOrDying() || (!target.isRemoved() && target.getHealth() > 0f))) {
            if (target instanceof GodTarget gt) {
                try {
                    gt.unbound_forceDropLoot(level, source);
                } catch (Throwable ignored) {}
                try {
                    gt.unbound_forceZeroHealth();
                } catch (Throwable ignored) {}
            }
            if (target.isMultipartEntity()) {
                var parts = target.getParts();
                if (parts != null) {
                    for (var part : parts) {
                        if (part != null && !part.isRemoved()) part.remove(Entity.RemovalReason.KILLED);
                    }
                }
            }
            try {
                target.remove(Entity.RemovalReason.KILLED);
            } catch (Throwable ignored) {}
            if (!target.isRemoved()) {
                try {
                    target.setRemoved(Entity.RemovalReason.KILLED);
                } catch (Throwable ignored) {}
            }
        }
    }
}
