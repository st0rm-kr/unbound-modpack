package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.UnboundNativeSpace;
import me.moltea.unbound.client.space.SpaceEye;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=SpaceEye.class,remap=false)
abstract class SpaceEyeMixin {
    @Inject(method="space",at=@At("HEAD"),cancellable=true)
    private static void megaSpace(ClientLevel level,CallbackInfoReturnable<ResourceKey<Level>> cir) {
        var space=UnboundNativeSpace.space(level);
        if(space!=null) cir.setReturnValue(space);
    }

    @Inject(method="position",at=@At("HEAD"),cancellable=true)
    private static void megaPosition(CallbackInfoReturnable<Vec3> cir) {
        var eye=UnboundNativeSpace.eye();
        if(eye!=null) cir.setReturnValue(eye);
    }

    @Inject(method="orient",at=@At("HEAD"),cancellable=true)
    private static void megaOrient(Matrix4f matrix,CallbackInfoReturnable<Matrix4f> cir) {
        var rotation=UnboundNativeSpace.rotation();
        if(rotation!=null) cir.setReturnValue(matrix.rotate(rotation));
    }

    @Inject(method="toSpace",at=@At("HEAD"),cancellable=true)
    private static void megaVector(Vector3f direction,CallbackInfoReturnable<Vector3f> cir) {
        var rotation=UnboundNativeSpace.rotation();
        if(rotation!=null) cir.setReturnValue(rotation.conjugate().transform(direction));
    }
}
