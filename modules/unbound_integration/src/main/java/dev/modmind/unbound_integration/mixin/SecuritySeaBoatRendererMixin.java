package dev.modmind.unbound_integration.mixin;

import net.minecraft.client.model.ChestRaftModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SecurityCraft's SecuritySeaBoatRenderer.createBoatModel only checks {@code type == Boat.Type.BAMBOO}
 * when deciding between a raft model and a boat model. Modded raft Boat.Type entries (such as
 * Cultural Delights' beanstalk raft) do not contain a {@code water_patch} child in their baked
 * ModelPart, causing SecuritySeaBoatModel (extending ChestBoatModel) to throw NoSuchElementException
 * during BoatRenderer's super constructor and abort client resource loading.
 */
@Pseudo
@Mixin(targets = "net.geforcemods.securitycraft.renderers.SecuritySeaBoatRenderer", remap = false)
public abstract class SecuritySeaBoatRendererMixin {
    @Inject(method = "createBoatModel", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$handleModdedRaftBoatModel(
            EntityRendererProvider.Context context,
            Boat.Type type,
            boolean chestBoat,
            CallbackInfoReturnable<ListModel<Boat>> cir) {
        if (type == Boat.Type.BAMBOO) {
            return;
        }
        ModelPart modelPart = context.bakeLayer(ModelLayers.createChestBoatModelName(type));
        if (!modelPart.hasChild("water_patch")) {
            try {
                cir.setReturnValue(new ChestRaftModel(modelPart));
            } catch (RuntimeException fallback) {
                cir.setReturnValue(new ChestRaftModel(context.bakeLayer(ModelLayers.createChestBoatModelName(Boat.Type.BAMBOO))));
            }
        }
    }
}
