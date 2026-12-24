package dev.modmind.unbound_integration.mixin;

import com.google.gson.JsonElement;
import dev.modmind.unbound_integration.unify.ItemUnification;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rewrites duplicate ingredient inputs to shared #c:... tags and duplicate
 * outputs to canonical items across ALL 248 mods' recipe JSONs before codecs
 * or KubeJS parse them.
 */
@Mixin(value = RecipeManager.class, priority = 500)
public abstract class RecipeUnifierMixin {
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"))
    private void unbound$unifyRecipeJson(Map<ResourceLocation, JsonElement> object,
                                         ResourceManager resourceManager,
                                         ProfilerFiller profiler,
                                         CallbackInfo ci) {
        ItemUnification.unifyAll(object);
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"), order = 1100)
    private void unbound$filterCornUnpacking(Map<ResourceLocation, JsonElement> object,
                                             ResourceManager manager, ProfilerFiller profiler, CallbackInfo ci) {
        // Chinese Food adds one unpacking per corn at HEAD. Keep the native canonical ID.
        if (object.containsKey(ResourceLocation.parse("kaleidoscope_chinesefood:corn_ristra_to_culturaldelights_corn_cob"))) {
            for (String suffix : java.util.List.of("corn_delight_corn", "farm_and_charm_corn", "hearthandharvest_corn")) {
                object.remove(ResourceLocation.parse("kaleidoscope_chinesefood:corn_ristra_to_" + suffix));
            }
        }
    }
}
