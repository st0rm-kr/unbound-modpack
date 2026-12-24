package dev.modmind.unbound_integration.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Do not auto-import the shapeless recipe into the mixer alongside its explicit bottle-return recipe. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity", remap = false)
public abstract class BearnaiseMixerMixin {
    @Unique private static final ResourceLocation unbound$crafting = ResourceLocation.parse("bakeries:bearnaise");
    @Unique private static final ResourceLocation unbound$mixing = ResourceLocation.parse("unbound:compat/bakeries_mixing_bearnaise");

    @Inject(method = "matchStaticFilters", at = @At("HEAD"), cancellable = true)
    private void unbound$preferMixing(RecipeHolder<?> recipe, CallbackInfoReturnable<Boolean> cir) {
        if (!unbound$crafting.equals(recipe.id())) return;
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level != null && level.getRecipeManager().byKey(unbound$mixing).isPresent()) {
            cir.setReturnValue(false);
        }
    }
}
