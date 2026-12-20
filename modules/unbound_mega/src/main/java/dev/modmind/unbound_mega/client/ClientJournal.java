package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.core.journal.JournalCache;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import dev.modmind.unbound_mega.machine.Machines;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientJournal {
    private ClientJournal() {}

    public static void install(IEventBus bus) {
        dev.modmind.unbound_mega.orbit.Caller.display=CallerScreen::receive;
        dev.modmind.unbound_mega.client.render.SurfaceRenderer.install(bus);
        QuantumElevatorClient.install();
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(Machines.SELECT.get(), TargetScreen::new));
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(Machines.MACHINE.get(), MachineScreen::new));
        dev.modmind.unbound_mega.machine.CosmosNetwork.show = HolotableScreen::receive;
        dev.modmind.unbound_mega.machine.CosmosNetwork.rayGrid = RayGridScreen::receive;
        NeoForge.EVENT_BUS.addListener(ClientJournal::disconnect);
    }

    private static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        JournalCache.clear();
        dev.modmind.unbound_mega.machine.CosmosNetwork.channelPeers=null;
    }
}
