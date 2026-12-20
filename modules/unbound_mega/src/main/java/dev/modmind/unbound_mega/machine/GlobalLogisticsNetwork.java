package dev.modmind.unbound_mega.machine;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import static dev.modmind.unbound_mega.machine.Machines.Role.PLANETARY_LOGISTICS_PAD;

public final class GlobalLogisticsNetwork extends SavedData {
    public record Pad(BlockPos pos, LogisticsMode mode, String channel) {}
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> DELIVERY =
            net.minecraft.server.level.TicketType.create("unbound_mega:delivery",Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong),60);
    private final Map<BlockPos,Pad> pads = new LinkedHashMap<>();
    private static final Factory<GlobalLogisticsNetwork> FACTORY = new Factory<>(GlobalLogisticsNetwork::new, GlobalLogisticsNetwork::load);

    public static GlobalLogisticsNetwork get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY,"unbound_mega_logistics");
    }
    public void put(Pad pad) {
        if (!pad.equals(pads.put(pad.pos(),pad))) setDirty();
    }
    void remove(BlockPos pos) { if (pads.remove(pos) != null) setDirty(); }
    public List<Pad> peers(String channel) {
        return pads.values().stream().filter(pad -> channel.equals(pad.channel())).toList();
    }
    public CompoundTag summary() {
        var result = new CompoundTag();
        pads.values().forEach(pad -> result.putInt(pad.channel(),result.getInt(pad.channel())+1));
        return result;
    }
    @Override public CompoundTag save(CompoundTag root, HolderLookup.Provider lookup) {
        var entries = new ListTag();
        for (var pad : pads.values()) {
            var tag = new CompoundTag();
            tag.putLong("pos",pad.pos().asLong());
            tag.putString("mode",pad.mode().name());
            tag.putString("channel",pad.channel());
            entries.add(tag);
        }
        root.put("pads",entries);
        return root;
    }
    public static GlobalLogisticsNetwork load(CompoundTag root, HolderLookup.Provider lookup) {
        var network = new GlobalLogisticsNetwork();
        for (var value : root.getList("pads",10)) {
            var tag = (CompoundTag)value;
            var pos = BlockPos.of(tag.getLong("pos"));
            network.pads.put(pos,new Pad(pos,LogisticsMode.valueOf(tag.getString("mode")),tag.getString("channel")));
        }
        return network;
    }
    public RoundRobin.Result route(String channel, int cursor, java.util.function.Predicate<Pad> accept) {
        var receivers = peers(channel).stream().filter(pad -> pad.mode()==LogisticsMode.DEMAND).toList();
        return RoundRobin.distribute(cursor,receivers.size(),1,index -> accept.test(receivers.get(index)));
    }
    int send(ServerLevel world, MachineEntity source, int cursor) {
        if (source.mode()!=LogisticsMode.SUPPLY || source.buffers.power.getEnergyStored()<1000) return cursor;
        boolean cargo = false;
        for (int slot=0;slot<source.buffers.getSlots();slot++) if (!source.buffers.getStackInSlot(slot).isEmpty()) { cargo=true; break; }
        if (!cargo) return cursor;
        var pending = new ArrayList<net.minecraft.world.level.ChunkPos>(1);
        var result = route(source.channel(),cursor,pad -> {
            if (!world.hasChunkAt(pad.pos())) {
                if (pending.isEmpty()) pending.add(new net.minecraft.world.level.ChunkPos(pad.pos()));
                return false;
            }
            if (!(world.getBlockEntity(pad.pos()) instanceof MachineEntity dest) || dest.role!=PLANETARY_LOGISTICS_PAD
                    || dest.mode()!=LogisticsMode.DEMAND || !dest.channel().equals(source.channel())) {
                remove(pad.pos());
                return false;
            }
            for (int slot=0; slot<source.buffers.getSlots(); slot++) {
                var stack = source.buffers.inventory.extractItem(slot,64,true);
                if (stack.isEmpty()) continue;
                int sent = stack.getCount()-ItemHandlerHelper.insertItemStacked(dest.buffers.inventory,stack,false).getCount();
                if (sent==0) continue;
                source.buffers.inventory.extractItem(slot,sent,false);
                source.buffers.power.extractEnergy(1000,false);
                source.pulse();
                dest.pulse();
                CosmosNetwork.flight(world,source.getBlockPos(),dest.getBlockPos(),BuiltInRegistries.ITEM.getKey(stack.getItem()),sent);
                return true;
            }
            return false;
        });
        if (!pending.isEmpty()) world.getChunkSource().addRegionTicket(DELIVERY,pending.getFirst(),2,pending.getFirst());
        return result.next();
    }
}
