package dev.modmind.unbound_mega.client.render;

import dev.modmind.unbound_mega.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid="unbound_mega",value=Dist.CLIENT)
public final class PlacementPreviewRenderer {
    @SubscribeEvent public static void preview(RenderLevelStageEvent event) {
        if (event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || ShaderPass.SHADOW.getAsBoolean()) return;
        var game=Minecraft.getInstance();
        var player=game.player;
        if (player==null || player.isSpectator() || !(game.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK) return;
        for (var hand:InteractionHand.values()) {
            var held=player.getItemInHand(hand);
            if (!(held.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof MachineBlock block)
                    || Footprint.height(block.role())<=1) continue;
            var context=new BlockPlaceContext(player,hand,held,hit);
            var base=context.getClickedPos();
            var camera=event.getCamera().getPosition();
            var pose=event.getPoseStack();
            pose.pushPose();
            pose.translate(-camera.x,-camera.y,-camera.z);
            var buffers=game.renderBuffers().bufferSource();
            var cells=new java.util.LinkedHashMap<BlockPos,Integer>();
            Footprint.preview(base,block.role(),cell -> {
                var level=context.getLevel();
                boolean core=base.equals(cell);
                boolean clear=level.hasChunkAt(cell) && !level.isOutsideBuildHeight(cell) && level.getWorldBorder().isWithinBounds(cell)
                        && level.getBlockEntity(cell)==null && block.permitted(level,cell)
                        && (core?context.canPlace():level.getBlockState(cell).canBeReplaced())
                        && (block.role().elevator() && cell.getY()>base.getY() || level.isUnobstructed(block.defaultBlockState(),cell,CollisionContext.empty()));
                int color=!clear?0x55FF3344:core?0x4489FFFF:0x263EE8FF;
                cells.put(cell,color);
            });
            var fill=buffers.getBuffer(RenderType.debugFilledBox());
            cells.forEach((cell,color) -> {
                var box=new AABB(cell).deflate(.014);
                float red=(color>>16&255)/255f, green=(color>>8&255)/255f, blue=(color&255)/255f;
                LevelRenderer.addChainedFilledBoxVertices(pose,fill,box.minX,box.minY,box.minZ,
                        box.maxX,box.maxY,box.maxZ,red,green,blue,(color>>>24)/255f);
            });
            buffers.endBatch(RenderType.debugFilledBox());
            var lines=buffers.getBuffer(RenderType.lines());
            cells.forEach((cell,color) -> LevelRenderer.renderLineBox(pose,lines,new AABB(cell).deflate(.014),
                    (color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,.93f));
            buffers.endBatch(RenderType.lines());
            pose.popPose();
            return;
        }
    }
}
