package dev.modmind.unbound_integration;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem;

/** Behavior stays outside the editable item definition. The client schedules opening
 * at normal priority before this common listener consumes the use at LOWEST. */
public final class JournalItem {
    private static final ResourceLocation ID=ResourceLocation.parse(PackJournal.ITEM);
    private JournalItem() {}
    public static boolean matches(ItemStack stack) { return ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())); }

    static void register(IEventBus modBus,IEventBus game) {
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) e.accept(BuiltInRegistries.ITEM.get(ID));
        });
        game.addListener(EventPriority.LOWEST,(RightClickItem e) -> {
            if (!matches(e.getItemStack())) return;
            if (e.getEntity() instanceof ServerPlayer player) GuideServer.note(player,"item",PackJournal.ITEM,1);
            e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide()));
            e.setCanceled(true);
        });
    }
}
