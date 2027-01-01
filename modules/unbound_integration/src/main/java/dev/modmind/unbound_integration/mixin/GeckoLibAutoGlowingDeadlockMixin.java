package dev.modmind.unbound_integration.mixin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import software.bernie.geckolib.cache.texture.AutoGlowingTexture;

/**
 * Fixes a single-thread reentrant self-deadlock in GeckoLib 4.9.6 AutoGlowingTexture.loadTexture():
 * when a glowing GeckoLib entity (such as Hybrid Aquatic mobs) dies and Physics Mod renders its
 * death fragments inside ClientboundEntityEventPacket.handle (ReentrantBlockableEventLoop.doRunTask),
 * Minecraft.scheduleExecutables() returns true because reentrantCount > 0. Calling
 * minecraft.submit(...).get() therefore enqueues the texture lookup behind the currently blocked
 * Render thread and permanently freezes the client waiting for itself.
 */
@Pseudo
@Mixin(value = AutoGlowingTexture.class, remap = false)
public abstract class GeckoLibAutoGlowingDeadlockMixin {

    @Redirect(
            method = "loadTexture",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;submit(Ljava/util/function/Supplier;)Ljava/util/concurrent/CompletableFuture;"
            ),
            require = 0
    )
    private <V> CompletableFuture<V> unbound$avoidReentrantSelfDeadlock(Minecraft minecraft, Supplier<V> supplier) {
        if (minecraft.isSameThread()) {
            return CompletableFuture.completedFuture(supplier.get());
        }
        return minecraft.submit(supplier);
    }
}
