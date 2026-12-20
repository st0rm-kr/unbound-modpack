package dev.modmind.unbound_equipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;

/** Public bridge implemented by LivingEntityGodMixin so non-mixin classes never reference mixin packages directly. */
public interface GodTarget {
    void unbound_forceZeroHealth();
    void unbound_forceDropLoot(ServerLevel level, DamageSource source);
}
