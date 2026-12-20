package dev.modmind.unbound_mega.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.*;

public final class MachineMenu extends AbstractContainerMenu {
    public final BlockPos pos;
    public final Machines.Role role;
    public final String channel;
    public final ContainerData data;
    final MachineEntity machine;

    public MachineMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id,inv,null,buf.readBlockPos(),buf.readEnum(Machines.Role.class),buf.readUtf(32));
    }
    static void open(ServerPlayer player, MachineEntity machine) {
        player.openMenu(new SimpleMenuProvider((id,inv,user) -> new MachineMenu(id,inv,machine,machine.getBlockPos(),machine.role,machine.channel()),
                machine.getBlockState().getBlock().getName()),buf -> {
            buf.writeBlockPos(machine.getBlockPos());
            buf.writeEnum(machine.role);
            buf.writeUtf(machine.channel(),32);
        });
        CosmosNetwork.peers(player,machine);
    }
    private int refresh;
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (machine!=null && ++refresh>=10) {
            refresh=0;
            for (var user : ((net.minecraft.server.level.ServerLevel)machine.getLevel()).players())
                if (user.containerMenu==this && stillValid(user)) CosmosNetwork.peers(user,machine);
        }
    }
    private MachineMenu(int id, Inventory inv, MachineEntity machine, BlockPos pos, Machines.Role role, String channel) {
        super(Machines.MACHINE.get(),id);
        this.pos = pos;
        this.role = role;
        this.machine = machine;
        this.channel = channel;
        data = machine == null ? new SimpleContainerData(6) : new ContainerData() {
            public int get(int index) {
                var power = machine.buffers.power;
                return switch (index) {
                    case 0 -> power.getEnergyStored() & 65535;
                    case 1 -> power.getEnergyStored() >>> 16;
                    case 2 -> power.getMaxEnergyStored() & 65535;
                    case 3 -> power.getMaxEnergyStored() >>> 16;
                    case 4 -> machine.progress();
                    default -> machine.mode().ordinal();
                };
            }
            public void set(int index,int value) {}
            public int getCount() { return 6; }
        };
        addDataSlots(data);
        var items = machine == null ? new ItemStackHandler(27) : machine.buffers.inventory;
        for (int index=0; index<27; index++) {
            int slot = index;
            addSlot(new SlotItemHandler(items,index,TerminalLayout.x(index),TerminalLayout.y(index)) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return machine == null || machine.buffers.isItemValid(slot,stack);
                }
                @Override public int getMaxStackSize(ItemStack stack) {
                    if (machine==null) return super.getMaxStackSize(stack);
                    int accepted = stack.getCount()-machine.buffers.insertItem(slot,stack,true).getCount();
                    return Math.min(stack.getMaxStackSize(),getItem().getCount()+accepted);
                }
            });
        }
        for (int index=0; index<27; index++) addSlot(new Slot(inv,index+9,TerminalLayout.x(27+index),TerminalLayout.y(27+index)));
        for (int index=0; index<9; index++) addSlot(new Slot(inv,index,TerminalLayout.x(54+index),TerminalLayout.y(54+index)));
    }
    public int energy() { return (data.get(0)&65535) | data.get(1)<<16; }
    public int maxEnergy() { return (data.get(2)&65535) | data.get(3)<<16; }
    public int progress() { return data.get(4); }
    public LogisticsMode mode() { return LogisticsMode.values()[data.get(5)]; }
    @Override public boolean stillValid(Player player) {
        return machine==null || !machine.isRemoved() && player.level()==machine.getLevel() && player.canInteractWithBlock(pos,3);
    }
    @Override public ItemStack quickMoveStack(Player player,int index) {
        if (index<0 || index>=slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        var slot = slots.get(index);
        var stack = slot.getItem();
        var copy = stack.copy();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (index<27) {
            if (!moveItemStackTo(stack,27,63,true)) return ItemStack.EMPTY;
        } else {
            if (machine==null) return ItemStack.EMPTY;
            var rest = ItemHandlerHelper.insertItemStacked(machine.buffers,stack,false);
            if (rest.getCount()==stack.getCount()) return ItemStack.EMPTY;
            stack.setCount(rest.getCount());
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }
}