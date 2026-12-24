package dev.modmind.unbound_integration.mixin;

import net.firemuffin303.muffinsmcapi.network.CameraShakePacket;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Oven API 0.1.0 registers this required S2C channel only in its physical client entry point. */
@Pseudo
@Mixin(targets = "net.firemuffin303.muffinsmcapi.forge.MuffinsOvenAPINeoForge", remap = false)
public abstract class MuffinsServerPayloadMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void unbound$registerCameraShake(IEventBus bus, CallbackInfo ci) {
        bus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(
                CameraShakePacket.TYPE, CameraShakePacket.STREAM_CODEC, (packet, context) -> {
                    // Dedicated servers only encode this payload. The original client handles playback.
                    throw new IllegalStateException("Unexpected serverbound camera shake");
                }));
    }
}
