package dev.modmind.unbound_mega.orbit;

import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import net.minecraft.world.level.Level;

public final class OrbitalJurisdiction {
    public static int stage(Level level) {
        var planet = level.dimension().location();
        int best = 0;
        for (var def : ENGINE.definitions()) {
            if (!def.type().getPath().equals("orbital_hub")) continue;
            if (hosts(def.id().getPath(), String.valueOf(def.hostDimension()), planet.toString(), ENGINE.state().commissioned(def.id())))
                best = Math.max(best, ENGINE.state().view(def.id()).currentStage());
        }
        return best;
    }
    public static boolean hosts(String id, String host, String planet, boolean commissioned) {
        return id.equals("earth_orbital_hub") ? planet.equals("minecraft:overworld") : commissioned && planet.equals(host);
    }
    public static boolean allows(boolean local, int here, int there) {
        return local ? here >= 1 : here >= 2 && there >= 2;
    }
    public static boolean accessible(Level here, Level there) {
        return there != null && allows(here == there, stage(here), stage(there));
    }
}
