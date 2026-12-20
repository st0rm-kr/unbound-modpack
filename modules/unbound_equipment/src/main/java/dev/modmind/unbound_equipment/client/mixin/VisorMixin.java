package dev.modmind.unbound_equipment.client.mixin;

import dev.modmind.unbound_equipment.client.Displays;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=LightTexture.class,remap=false)
abstract class VisorMixin {
    @ModifyArg(method="updateLightTexture",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/LightTexture;getBrightness(Lnet/minecraft/world/level/dimension/DimensionType;I)F",
        ordinal=1),index=1,require=0)
    private int unboundEquipment$light(int light){
        return light+Math.round(Math.max(0,10-light)*Displays.brightness());
    }
}
