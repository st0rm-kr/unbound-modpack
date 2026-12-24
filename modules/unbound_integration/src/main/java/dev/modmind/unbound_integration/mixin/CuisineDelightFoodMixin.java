package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.compat.CuisineDelightFoodHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.xkmc.cuisinedelight.content.item.BaseFoodItem", remap = false)
public abstract class CuisineDelightFoodMixin {
    @Inject(method = "getFoodProperties", at = @At("RETURN"), cancellable = true)
    private void unbound$fallbackFoodProperties(
            ItemStack stack, LivingEntity entity, CallbackInfoReturnable<FoodProperties> cir) {
        if (cir.getReturnValue() == null) {
            cir.setReturnValue(CuisineDelightFoodHelper.getFallbackFood(stack));
        }
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void unbound$fallbackUseDuration(
            ItemStack stack, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if (!CuisineDelightFoodHelper.hasCookedFoodData(stack)) {
            cir.setReturnValue(32);
        }
    }

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void unbound$fallbackFinishUsing(
            ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (!CuisineDelightFoodHelper.hasCookedFoodData(stack)) {
            cir.setReturnValue(CuisineDelightFoodHelper.finishFallbackEating(
                    (Item) (Object) this, stack, level, entity));
        }
    }

    @Inject(method = "appendHoverText", at = @At("HEAD"), cancellable = true)
    private void unbound$fallbackHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            List<Component> tooltip,
            TooltipFlag flag,
            CallbackInfo ci) {
        if (!CuisineDelightFoodHelper.hasDisplayData(stack) && !CuisineDelightFoodHelper.hasCookedFoodData(stack)) {
            tooltip.add(CuisineDelightFoodHelper.wokCookedTooltip());
            ci.cancel();
        }
    }
}
