package dev.modmind.unbound_integration.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Tuple;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixes JEI / inventory / hand client rendering crashes on all FramedBlocks double blocks
 * (e.g. Framed Divided Slab, Framed Double Slab/Stairs/Panel/Slope).
 *
 * Root cause: during early client resource reload (before ModelManager finishes populating
 * BlockModelShaper and missingModel), graphics/CTM mods inspect baked models, causing
 * FramedDoubleBlockModel.getModels() to permanently cache Tuple(null, null) in `this.models`.
 * Every subsequent render in JEI or inventory then throws NPE on Tuple.getA().getQuads(...).
 */
@Pseudo
@Mixin(targets = "xfacthd.framedblocks.client.model.FramedDoubleBlockModel", remap = false)
public abstract class FramedDoubleBlockModelMixin extends BakedModelWrapper<BakedModel> {
    @Shadow
    private Tuple<BakedModel, BakedModel> models;

    @Shadow
    @Final
    private Tuple<BlockState, BlockState> dummyStates;

    protected FramedDoubleBlockModelMixin(BakedModel originalModel) {
        super(originalModel);
    }

    @Inject(method = "getModels", at = @At("HEAD"), cancellable = true)
    private void unbound$guardLazyModels(CallbackInfoReturnable<Tuple<BakedModel, BakedModel>> cir) {
        Tuple<BakedModel, BakedModel> cached = this.models;
        if (cached != null && cached.getA() != null && cached.getB() != null) {
            cir.setReturnValue(cached);
            return;
        }

        // Clear any prematurely cached null tuple so we can resolve properly once baking completes
        this.models = null;

        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher dispatcher = mc != null ? mc.getBlockRenderer() : null;
        BakedModel missing = mc != null && mc.getModelManager() != null
                ? mc.getModelManager().getMissingModel()
                : null;

        BakedModel modelA = null;
        BakedModel modelB = null;
        if (dispatcher != null && this.dummyStates != null) {
            BlockState stateA = this.dummyStates.getA();
            BlockState stateB = this.dummyStates.getB();
            if (stateA != null) {
                modelA = dispatcher.getBlockModel(stateA);
            }
            if (stateB != null) {
                modelB = dispatcher.getBlockModel(stateB);
            }
        }

        // Only permanently cache once ModelManager is initialized and both half-models are real baked models
        if (modelA != null && modelB != null && missing != null && modelA != missing && modelB != missing) {
            Tuple<BakedModel, BakedModel> resolved = new Tuple<>(modelA, modelB);
            this.models = resolved;
            cir.setReturnValue(resolved);
            return;
        }

        // During early reload (before BlockModelShaper cache is ready), return a safe non-cached fallback
        BakedModel fallback = this.originalModel != null ? this.originalModel : missing;
        BakedModel safeA = modelA != null ? modelA : fallback;
        BakedModel safeB = modelB != null ? modelB : fallback;
        if (safeA != null && safeB != null) {
            cir.setReturnValue(new Tuple<>(safeA, safeB));
        }
    }
}
