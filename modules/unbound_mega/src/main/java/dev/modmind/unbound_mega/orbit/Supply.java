package dev.modmind.unbound_mega.orbit;

import dev.modmind.unbound_mega.compat.ae2.GridStore;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.*;

public final class Supply {
    public interface Job { int poll(); }
    public interface Store {
        void list(Supply supply);
        int take(ItemStack key,int count);
        ItemStack put(ItemStack stack);
        default Job craft(ItemStack key,int count) { return null; }
    }
    public record Row(ItemStack key,long stock,boolean craftable) {}
    private record Key(ItemStack stack) {
        public int hashCode() { return ItemStack.hashItemAndComponents(stack); }
        public boolean equals(Object other) { return other instanceof Key key && ItemStack.isSameItemSameComponents(stack,key.stack); }
    }
    final Map<Key,Row> rows = new LinkedHashMap<>();
    final Map<Object,Store> stores = new LinkedHashMap<>();
    public static long aggregate(long before,long added) { return before + Math.min(Long.MAX_VALUE-before,added); }
    public void offer(ItemStack stack,long count,boolean craftable) {
        if (stack.isEmpty() || count < 0) return;
        var key = stack.copyWithCount(1);
        rows.compute(new Key(key),(item,old) -> old == null ? new Row(key,count,craftable) :
                new Row(key,aggregate(old.stock,count),old.craftable || craftable));
    }
    public Supply(ServerPlayer player,String channel) {
        var here = player.serverLevel();
        var seen = new HashSet<net.minecraft.core.GlobalPos>();
        for (var entry : GlobalSupplyNetwork.get(here).entries()) {
            if (entry.beacon() || !entry.name().equals(channel)) continue;
            var level = here.getServer().getLevel(entry.pos().dimension());
            var pos = entry.pos().pos();
            if (!OrbitalJurisdiction.accessible(here,level) || !level.hasChunkAt(pos)
                    || !(level.getBlockEntity(pos) instanceof Station port) || port.kind != Surface.Kind.ORBITAL_SUPPLY_PORT
                    || !port.label.equals(channel)) continue;
            for (var side : Direction.values()) {
                var adjacent = pos.relative(side);
                if (!level.hasChunkAt(adjacent)) continue;
                if (ModList.get().isLoaded("ae2") && GridStore.connect(stores,player,level,adjacent,side.getOpposite())) continue;
                var handler = level.getCapability(Capabilities.ItemHandler.BLOCK,adjacent,side.getOpposite());
                if (handler != null && seen.add(net.minecraft.core.GlobalPos.of(level.dimension(),adjacent)))
                    stores.putIfAbsent(handler,new Handler(handler));
            }
        }
    }
    List<Row> catalog() {
        stores.values().forEach(store -> store.list(this));
        return List.copyOf(rows.values());
    }
    ItemStack put(ItemStack stack) {
        for (var store : stores.values()) {
            stack = store.put(stack);
            if (stack.isEmpty()) break;
        }
        return stack;
    }
    ItemStack take(ItemStack key,int count) {
        int got = 0;
        for (var store : stores.values()) {
            got += store.take(key,count-got);
            if (got == count) break;
        }
        return key.copyWithCount(got);
    }
    private record Handler(IItemHandler handler) implements Store {
        public void list(Supply supply) {
            for (int slot=0;slot<handler.getSlots();slot++) {
                var stack = handler.getStackInSlot(slot);
                if (!stack.isEmpty() && !handler.extractItem(slot,1,true).isEmpty()) supply.offer(stack,stack.getCount(),false);
            }
        }
        public ItemStack put(ItemStack stack) { return ItemHandlerHelper.insertItem(handler,stack,false); }
        public int take(ItemStack key,int count) {
            int got=0;
            for (int slot=0;slot<handler.getSlots() && got<count;slot++) {
                if (ItemStack.isSameItemSameComponents(key,handler.extractItem(slot,count-got,true)))
                    got+=handler.extractItem(slot,count-got,false).getCount();
            }
            return got;
        }
    }
}
