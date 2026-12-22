package dev.modmind.unbound_integration;

import dev.modmind.unbound_integration.unify.UnifyDropLootModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import static net.minecraft.commands.Commands.literal;

@Mod(ModMindEntry.MOD_ID)
public final class ModMindEntry {
    public static final String MOD_ID = "unbound_integration";

    public ModMindEntry(IEventBus modBus) {
        IEventBus game = NeoForge.EVENT_BUS;
        FrontierTab.register(modBus);
        JournalItem.register(modBus, game);
        UnifyDropLootModifier.register(modBus);
        modBus.addListener(GuideNetwork::register);
        GuideServer.register(game);
        game.addListener((RegisterCommandsEvent event) ->
                event.getDispatcher().register(literal("ubintegration").then(GuideCommands.tree())));
    }
}
