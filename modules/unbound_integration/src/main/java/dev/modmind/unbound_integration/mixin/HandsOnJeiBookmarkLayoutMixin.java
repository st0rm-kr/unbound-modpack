package dev.modmind.unbound_integration.mixin;

import dev.modmind.unbound_integration.client.HandsOnBookState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hands-On Vanilla's JEI screen handler hardcodes guiLeft() = 0, leaving zero horizontal space
 * on the left edge so JEI hides its Bookmark Overlay while focused on a Hands-On crafting table.
 * Reserve a symmetric left margin (up to 22% of screen width) whenever the 3D recipe book is closed,
 * and yield back to guiLeft() = 0 while the 3D book is open so bookmarks never overlap the book.
 */
@Pseudo
@Mixin(targets = "com.pockyl.handson_vanilla.compat.jei.VanillaJeiPlugin$2", remap = false)
public abstract class HandsOnJeiBookmarkLayoutMixin {
    @Shadow
    @Final
    int val$middle;

    @Shadow
    @Final
    int val$width;

    @Unique
    private boolean unbound$computed;

    @Unique
    private int unbound$cachedLeft;

    @Unique
    private int unbound$leftMargin() {
        if (!this.unbound$computed) {
            this.unbound$computed = true;
            if (HandsOnBookState.isBookOpen()) {
                this.unbound$cachedLeft = 0;
            } else {
                int rightMargin = Math.max(0, this.val$width - this.val$middle);
                int maxLeft = Math.max(0, Math.min(this.val$width * 22 / 100, this.val$middle - 160));
                this.unbound$cachedLeft = Math.min(rightMargin, maxLeft);
            }
        }
        return this.unbound$cachedLeft;
    }

    @Inject(method = "guiLeft", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$reserveLeftForJeiBookmarks(CallbackInfoReturnable<Integer> cir) {
        int left = unbound$leftMargin();
        if (left > 0) {
            cir.setReturnValue(left);
        }
    }

    @Inject(method = "guiXSize", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$keepRightEdgeAligned(CallbackInfoReturnable<Integer> cir) {
        int left = unbound$leftMargin();
        if (left > 0) {
            cir.setReturnValue(Math.max(1, this.val$middle - left));
        }
    }
}
