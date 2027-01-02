package dev.modmind.unbound_integration.mixin;

import com.perigrine3.createcybernetics.common.capabilities.ModAttachments;
import com.perigrine3.createcybernetics.common.capabilities.PlayerCyberwareData;
import com.perigrine3.createcybernetics.screen.custom.arm_cannon.ArmCannonWheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents Cybernetics' ArmCannonWheelScreen (bound to V by default) from popping up
 * an empty blue radial overlay when the player does not actually have an Arm Cannon cyberware
 * installed. Once an Arm Cannon is installed, pressing V works normally.
 */
@Mixin(value = ArmCannonWheelScreen.class, remap = false)
public abstract class CyberneticsArmCannonWheelGuardMixin {

    @Shadow
    private static ItemStack findInstalledArmCannonStack(PlayerCyberwareData data) {
        return ItemStack.EMPTY;
    }

    @Unique
    private static boolean unbound$hasInstalledArmCannon() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.hasData(ModAttachments.CYBERWARE)) {
            return false;
        }
        PlayerCyberwareData data = mc.player.getData(ModAttachments.CYBERWARE);
        if (data == null) {
            return false;
        }
        ItemStack stack = findInstalledArmCannonStack(data);
        return stack != null && !stack.isEmpty();
    }

    @Inject(method = "open(I)V", at = @At("HEAD"), cancellable = true)
    private static void unbound$guardOpen(int segments, CallbackInfo ci) {
        if (!unbound$hasInstalledArmCannon()) {
            ci.cancel();
        }
    }

    @Inject(method = "init()V", at = @At("HEAD"), cancellable = true)
    private void unbound$guardInit(CallbackInfo ci) {
        if (!unbound$hasInstalledArmCannon()) {
            ArmCannonWheelScreen.close();
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == (Object) this) {
                mc.setScreen(null);
            }
            ci.cancel();
        }
    }
}
