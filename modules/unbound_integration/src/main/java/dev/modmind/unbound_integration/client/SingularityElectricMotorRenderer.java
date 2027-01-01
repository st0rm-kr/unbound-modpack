package dev.modmind.unbound_integration.client;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import dev.modmind.unbound_integration.ModMindEntry;
import dev.modmind.unbound_integration.motor.SingularityElectricMotorBlock;
import dev.modmind.unbound_integration.motor.SingularityElectricMotorBlockEntity;
import dev.modmind.unbound_integration.motor.SingularityMotorRegistry;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Renders the rotating output half-shaft of the Singularity Electric Motor using both Create's
 * BlockEntityRenderer fallback and Flywheel's GPU-instanced OrientedRotatingVisual (compatible with
 * Flywheel, Iris shaders, and Colorwheel).
 */
@EventBusSubscriber(modid = ModMindEntry.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class SingularityElectricMotorRenderer extends KineticBlockEntityRenderer<SingularityElectricMotorBlockEntity> {

    public SingularityElectricMotorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(SingularityElectricMotorBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                SingularityMotorRegistry.SINGULARITY_ELECTRIC_MOTOR_BE.get(),
                SingularityElectricMotorRenderer::new
        );
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer
                .builder(SingularityMotorRegistry.SINGULARITY_ELECTRIC_MOTOR_BE.get())
                .factory((ctx, be, partialTick) -> new OrientedRotatingVisual<>(
                        ctx,
                        be,
                        partialTick,
                        Direction.SOUTH,
                        be.getBlockState().getValue(SingularityElectricMotorBlock.FACING),
                        Models.partial(AllPartialModels.SHAFT_HALF)
                ))
                .apply());
    }
}
