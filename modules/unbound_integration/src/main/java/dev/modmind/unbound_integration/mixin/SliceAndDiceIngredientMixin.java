package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.unify.ItemUnification;
import java.util.LinkedHashSet;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Restore canonical bottles after the generator separates drainable containers from solid alternatives. */
@Pseudo
@Mixin(targets = "com.possible_triangle.sliceanddice.compat.MixingRecipeGenerator", remap = false)
public abstract class SliceAndDiceIngredientMixin {
    @ModifyArg(method = "findFluids", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Ingredient;of(Ljava/util/stream/Stream;)Lnet/minecraft/world/item/crafting/Ingredient;"))
    private Stream<ItemStack> unbound$includeCanonicalItems(Stream<ItemStack> stream) {
        var items = stream.toList();
        var missing = new LinkedHashSet<ResourceLocation>();
        for (var stack : items) {
            if (!stack.getComponentsPatch().isEmpty()) continue;
            var id = ItemUnification.DROP_TO_CANONICAL.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
            if (id != null) missing.add(id);
        }
        for (var stack : items) missing.remove(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        return Stream.concat(items.stream(), missing.stream().map(BuiltInRegistries.ITEM::getOptional)
                .flatMap(java.util.Optional::stream).map(ItemStack::new));
    }
}
