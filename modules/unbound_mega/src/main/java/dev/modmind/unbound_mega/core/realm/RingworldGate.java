package dev.modmind.unbound_mega.core.realm;

import dev.modmind.unbound_mega.ModMindEntry;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import net.minecraft.world.entity.player.Player;

/**
 * Authoritative construction gate for the Ringworld megastructure.
 * Before the Ringworld is commissioned and completed through the Command Holotable + Mass Launcher,
 * it does not exist in space (no 3D model, no SpaceMap/HUD marker, no rocket destination, no landing).
 */
public final class RingworldGate {
    private RingworldGate() {}

    public static boolean isServerBuilt() {
        var engine = ModMindEntry.ENGINE;
        if (engine == null || engine.state() == null) return false;
        for (var def : engine.definitions()) {
            if ("ringworld".equals(def.type().getPath())
                    && engine.state().view(def.id()).currentStage() >= def.stages().size()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isClientBuilt() {
        return TravelNetwork.view != null && TravelNetwork.view.getBoolean("ringworldBuilt");
    }

    public static boolean isBuilt(Player player) {
        if (player != null && !player.level().isClientSide()) {
            return isServerBuilt();
        }
        return isBuilt();
    }

    public static boolean isBuilt() {
        var engine = ModMindEntry.ENGINE;
        if (engine != null && engine.state() != null) {
            return isServerBuilt();
        }
        return isClientBuilt();
    }
}
