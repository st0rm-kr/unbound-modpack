package dev.modmind.unbound_integration;

import com.lance5057.butchercraft.entity.ButchercraftVillagers;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLLoader;
import dev.modmind.unbound_integration.motor.SingularityMotorRegistry;
import dev.modmind.unbound_integration.prefab.PrefabUndergroundSupport;
import dev.modmind.unbound_integration.unify.TradeUnification;
import dev.modmind.unbound_integration.unify.UnifyDropLootModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import static net.minecraft.commands.Commands.literal;

@Mod(ModMindEntry.MOD_ID)
public final class ModMindEntry {
    public static final String MOD_ID = "unbound_integration";

    public ModMindEntry(IEventBus modBus) {
        IEventBus game = NeoForge.EVENT_BUS;
        FrontierTab.register(modBus);
        JournalItem.register(modBus, game);
        SingularityMotorRegistry.register(modBus);
        UnifyDropLootModifier.register(modBus);
        UnifyDropLootModifier.registerGameEvents(game);
        TradeUnification.register(game);
        // Butchercraft 2.6.5 fills its profession only in FMLClientSetupEvent.
        // Use the same factory before NeoForge snapshots and wraps dedicated-server trades.
        if (FMLLoader.getDist() == Dist.DEDICATED_SERVER && ModList.get().isLoaded("butchercraft")) {
            modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
                if (!VillagerTrades.TRADES.containsKey(ButchercraftVillagers.SLAUGHTER_PROFESSION.get())) {
                    ButchercraftVillagers.fillTradeData();
                }
            }));
        }
        modBus.addListener(GuideNetwork::register);
        GuideServer.register(game);
        game.addListener((ServerTickEvent.Post event) -> PrefabUndergroundSupport.tickDelayedDropSweeps());
        game.addListener((RegisterCommandsEvent event) ->
                event.getDispatcher().register(literal("ubintegration").then(GuideCommands.tree())));
    }
}
