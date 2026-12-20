package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.client.ClientJournal;
import dev.modmind.unbound_mega.compat.dyson.DysonCubeAdapter;
import net.neoforged.fml.ModList;
import dev.modmind.unbound_mega.core.MegaServer;
import dev.modmind.unbound_mega.machine.Machines;
import dev.modmind.unbound_mega_api.journal.MegaJournalProvider;
import dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl;
import dev.modmind.unbound_mega.core.journal.JournalPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(ModMindEntry.MOD_ID)
public final class ModMindEntry {
    public static final String MOD_ID = "unbound_mega";
    public static final MegaServer ENGINE = new MegaServer(new UnboundAdapterImpl());

    public ModMindEntry(IEventBus modBus) {
        modBus.addListener(JournalPayload::register);
        modBus.addListener(dev.modmind.unbound_mega.machine.CosmosNetwork::register);
        modBus.addListener(dev.modmind.unbound_mega.core.travel.TravelNetwork::register);
        Machines.register(modBus);
        dev.modmind.unbound_mega.core.sound.MegaSounds.register(modBus);
        dev.modmind.unbound_mega.core.realm.RingworldZones.register(modBus);
        dev.modmind.unbound_mega.orbit.Surface.register(modBus);
        dev.modmind.unbound_mega.elevator.QuantumElevator.register(modBus);
        if (ModList.get().isLoaded("dysoncubeproject")) ENGINE.bindDyson(DysonCubeAdapter::new);
        UnboundAdapterImpl.bootstrap(ENGINE);
        MegaJournalProvider.register(ENGINE::snapshot);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientJournal.install(modBus);
    }
}
