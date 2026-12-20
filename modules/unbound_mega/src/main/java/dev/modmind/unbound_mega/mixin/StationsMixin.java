package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeServer;
import me.moltea.unbound.space.SpaceMap;
import me.moltea.unbound.space.station.Stations;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Stations.class, remap = false)
abstract class StationsMixin {
    @Inject(method = "knows", at = @At("HEAD"), cancellable = true)
    private static void megaKnows(ServerPlayer player, SpaceMap.Body target, CallbackInfoReturnable<Boolean> cir) {
        if (UnboundNativeServer.knows(player, target)) cir.setReturnValue(true);
    }
}
