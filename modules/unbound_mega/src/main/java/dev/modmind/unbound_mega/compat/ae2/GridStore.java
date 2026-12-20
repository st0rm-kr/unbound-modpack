package dev.modmind.unbound_mega.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import dev.modmind.unbound_mega.orbit.Supply;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;

public record GridStore(IGrid grid,ServerLevel level,IActionSource source) implements Supply.Store {
    public static boolean connect(java.util.Map<Object,Supply.Store> stores,ServerPlayer player,ServerLevel world,BlockPos pos,Direction side) {
        var node = GridHelper.getExposedNode(world,pos,side);
        if (node == null) return false;
        if (node.isActive()) stores.putIfAbsent(node.getGrid(),new GridStore(node.getGrid(),world,IActionSource.ofPlayer(player)));
        return true;
    }
    public void list(Supply supply) {
        for (var entry : grid.getStorageService().getCachedInventory())
            if (entry.getKey() instanceof AEItemKey item) supply.offer(item.toStack(),entry.getLongValue(),false);
        for (var key : grid.getCraftingService().getCraftables(candidate -> candidate instanceof AEItemKey))
            if (key instanceof AEItemKey item) supply.offer(item.toStack(),0,true);
    }
    public int take(ItemStack stack,int count) {
        return (int)grid.getStorageService().getInventory().extract(AEItemKey.of(stack),count,Actionable.MODULATE,source);
    }
    public ItemStack put(ItemStack stack) {
        long accepted=grid.getStorageService().getInventory().insert(AEItemKey.of(stack),stack.getCount(),Actionable.MODULATE,source);
        return stack.copyWithCount(stack.getCount()-(int)accepted);
    }
    public Supply.Job craft(ItemStack stack,int count) {
        var service=grid.getCraftingService();
        var key=AEItemKey.of(stack);
        if (!service.isCraftable(key)) return null;
        var plan=service.beginCraftingCalculation(level,() -> source,key,count,CalculationStrategy.REPORT_MISSING_ITEMS);
        return new Supply.Job() {
            ICraftingLink link;
            public int poll() {
                if (link == null) {
                    if (!plan.isDone()) return 0;
                    try {
                        var result=plan.get();
                        if (result.simulation()) return -1;
                        var submission=service.submitJob(result,null,null,false,source);
                        if (!submission.successful()) return -1;
                        link=submission.link();
                    } catch (Exception failure) { return -1; }
                }
                return link == null || link.isCanceled() ? -1 : link.isDone() ? 1 : 0;
            }
        };
    }
}
