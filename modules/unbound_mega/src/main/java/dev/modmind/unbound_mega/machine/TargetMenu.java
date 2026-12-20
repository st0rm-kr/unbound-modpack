package dev.modmind.unbound_mega.machine;

import java.util.List;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public final class TargetMenu extends AbstractContainerMenu {
    public record Station(ResourceLocation id,int stage,int total,boolean bound) {}
    public final List<Station> targets;
    private final MachineEntity machine;

    public TargetMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, null, data.readList(buf -> new Station(buf.readResourceLocation(),buf.readVarInt(),buf.readVarInt(),buf.readBoolean())));
    }

    private TargetMenu(int id, MachineEntity machine, List<Station> targets) {
        super(Machines.SELECT.get(), id);
        this.machine = machine;
        this.targets = List.copyOf(targets);
    }

    static void open(ServerPlayer user, MachineEntity machine, List<ResourceLocation> choices) {
        if (choices.isEmpty()) {
            user.displayClientMessage(Component.translatable("menu.unbound_mega.empty"), true);
            return;
        }
        var bound=machine.project();
        var stations=choices.stream().map(id->{
            var def=ENGINE.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
            return new Station(id,ENGINE.state().view(id).currentStage(),def.stages().size(),bound!=null&&bound.id().equals(id));
        }).toList();
        user.openMenu(new SimpleMenuProvider((id, inventory, player) -> new TargetMenu(id, machine, stations),
                Component.translatable("menu.unbound_mega.target")),
                buf -> buf.writeCollection(stations, (out, station) -> {
                    out.writeResourceLocation(station.id());
                    out.writeVarInt(station.stage());
                    out.writeVarInt(station.total());
                    out.writeBoolean(station.bound());
                }));
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }

    @Override public boolean stillValid(Player player) {
        return machine == null || !machine.isRemoved() && player.level() == machine.getLevel()
                && player.canInteractWithBlock(machine.getBlockPos(), 1);
    }

    @Override public boolean clickMenuButton(Player player, int index) {
        if (!(player instanceof ServerPlayer user) || machine == null || !stillValid(user)
                || index < 0 || index >= targets.size() || !machine.choices().contains(targets.get(index).id())) return false;
        var id=targets.get(index).id();
        machine.bind(id,user);
        user.closeContainer();
        var selected=machine.project();
        if(selected!=null && selected.id().equals(id) && !machine.traveling()) machine.depart(user,selected);
        return true;
    }
}
