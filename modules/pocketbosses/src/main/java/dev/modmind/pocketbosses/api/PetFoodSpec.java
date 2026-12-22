package dev.modmind.pocketbosses.api;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

public record PetFoodSpec(float healAmount, int bonusXp, int affectionGain, int durationTicks,
                          Optional<Holder<MobEffect>> optionalEffect) {
    public PetFoodSpec(float heal,int xp,int affection) { this(heal,xp,affection,0,Optional.empty()); }
}
