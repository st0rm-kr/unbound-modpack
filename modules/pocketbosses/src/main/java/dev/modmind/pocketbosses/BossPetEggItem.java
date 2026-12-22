package dev.modmind.pocketbosses;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import dev.modmind.pocketbosses.api.PetSnapshotComponent;

public final class BossPetEggItem extends Item {
    public BossPetEggItem(Properties p) { super(p); }
    public static ItemStack make(BossDefinition d,UUID owner,boolean core) {
        var stack = new ItemStack(core?ModMindEntry.CORE.get():ModMindEntry.EGG.get());
        stack.set(ModMindEntry.SNAPSHOT.get(),PetSnapshotComponent.fresh(d.entityId(),owner,d.signature().color,
            core ? Optional.of(UUID.randomUUID()) : Optional.empty()));
        return stack;
    }
    @Override public InteractionResult useOn(UseOnContext ctx) {
        var stack = ctx.getItemInHand();
        var snap = stack.get(ModMindEntry.SNAPSHOT.get());
        if (snap == null || ctx.getPlayer()==null) return InteractionResult.FAIL;
        if (ctx.getLevel() instanceof ServerLevel level && ctx.getPlayer() instanceof ServerPlayer owner) {
            var pos = Vec3.atBottomCenterOf(ctx.getClickedPos().relative(ctx.getClickedFace()));
            PocketBossEntity pet = PocketBossEntity.spawn(level,pos,snap,owner);
            if (pet==null) {
                owner.displayClientMessage(Component.translatable("msg.pocketbosses.blocked"),true);
                return InteractionResult.FAIL;
            }
            var data = PlayerCodexData.of(owner);
            data.unlockedBosses.add(pet.bossId());
            if (data.preferredPrimaryBoss==null) data.select(pet);
            Network.sync(owner);
            pet.celebrate();
            stack.consume(1,owner);
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
        tooltip(stack,lines);
        lines.add(Component.translatable("tip.pocketbosses.hatch"));
    }
    static void tooltip(ItemStack stack,List<Component> lines) {
        var s = stack.get(ModMindEntry.SNAPSHOT.get());
        if (s!=null) {
            var style = Arrays.stream(Signature.values()).filter(k -> k.entity.equals(s.bossId())).findFirst();
            var name = s.customName().orElseGet(() -> style.map(k -> k.label("boss")).orElse(Component.literal(s.bossId().toString())));
            lines.add(Component.translatable("tip.pocketbosses.name",name,s.progression().level()).withColor(s.tint()));
        }
    }
}
