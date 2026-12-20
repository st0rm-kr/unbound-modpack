package dev.modmind.unbound_integration.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.modmind.unbound_integration.client.HandsOnBookState;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
        targets = {
            "com.pockyl.handson_vanilla.client.RecipeBook",
            "com.pockyl.handson_delight.client.RecipeBook",
            "com.pockyl.diegesis.api.client.book.Book"
        },
        remap = false
)
public abstract class HandsOnRecipeBookStateMixin {
    @Shadow(remap = false)
    private boolean wanted;

    @Shadow(remap = false)
    private float open;

    @Inject(method = "paint", at = @At("HEAD"), require = 0, remap = false)
    private void unbound$trackBookOpen(
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            CallbackInfo ci
    ) {
        if (this.wanted || this.open > 0.05f) {
            HandsOnBookState.reportOpen();
        }
    }
}
