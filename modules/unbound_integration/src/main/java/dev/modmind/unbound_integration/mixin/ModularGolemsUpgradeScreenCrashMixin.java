package dev.modmind.unbound_integration.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

/**
 * Fixes a client crash in Modular Golems 3.2.2 GolemUpgradeScreen#renderUpgradeInfo (line 168),
 * where the "golem" slot's ItemStack is checked for isEmpty() but blindly cast to GolemHolder
 * without an instanceof check (throwing ClassCastException when a non-GolemHolder item briefly
 * occupies the slot via inventory sorting / quick-move / tab switching).
 */
@Mixin(targets = "dev.xkmc.modulargolems.content.menu.table.GolemUpgradeScreen", remap = false)
public abstract class ModularGolemsUpgradeScreenCrashMixin {

    @Unique
    private static Class<?> unbound$golemHolderClass;
    @Unique
    private static Method unbound$getAsPredSlotMethod;
    @Unique
    private static boolean unbound$reflectionInitialized;

    @Unique
    private static void unbound$ensureInit(AbstractContainerMenu menu) {
        if (unbound$reflectionInitialized) {
            return;
        }
        unbound$reflectionInitialized = true;
        try {
            unbound$golemHolderClass = Class.forName("dev.xkmc.modulargolems.content.item.golem.GolemHolder");
            unbound$getAsPredSlotMethod = menu.getClass().getMethod("getAsPredSlot", String.class);
        } catch (Throwable ignored) {
            unbound$golemHolderClass = null;
            unbound$getAsPredSlotMethod = null;
        }
    }

    @Inject(method = "renderUpgradeInfo", at = @At("HEAD"), cancellable = true)
    private void unbound$guardNonGolemHolder(GuiGraphics graphics, CallbackInfo ci) {
        if (!((Object) this instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        AbstractContainerMenu menu = screen.getMenu();
        if (menu == null) {
            ci.cancel();
            return;
        }
        unbound$ensureInit(menu);
        if (unbound$golemHolderClass == null || unbound$getAsPredSlotMethod == null) {
            return;
        }
        try {
            Object predSlot = unbound$getAsPredSlotMethod.invoke(menu, "golem");
            if (predSlot instanceof Slot slot) {
                ItemStack stack = slot.getItem();
                if (stack.isEmpty() || !unbound$golemHolderClass.isInstance(stack.getItem())) {
                    ci.cancel();
                }
            }
        } catch (Throwable ignored) {
            // Do not interfere if upstream changes method layout
        }
    }
}
