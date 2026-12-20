package dev.modmind.unbound_mega.core.type;

import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import dev.modmind.unbound_mega_api.definition.WeightedOutput;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

public interface MegastructureType {
    boolean hasElevator(int stage);
    default WeightedOutput harvest(MegastructureDef def, int stage, RandomSource random) { return null; }

    final class Registry {
        private final Map<ResourceLocation, MegastructureType> types = new HashMap<>();

        public Registry() {
            register(ResourceLocation.parse("unbound_mega:mantle_drill"), new MantleDrill());
            register(ResourceLocation.parse("unbound_mega:wormhole_tap"), new WormholeTap());
            register(StellarForge.ID, new StellarForge());
            register(ResourceLocation.parse("unbound_mega:dyson_ring"), new DysonRing());
            register(ResourceLocation.parse("unbound_mega:orbital_hub"), new OrbitalHub());
            register(ResourceLocation.parse("unbound_mega:orbital_harvester"), new OrbitalHarvester());
            register(Ringworld.ID, new Ringworld());
        }

        public void register(ResourceLocation id, MegastructureType type) {
            if (types.putIfAbsent(id, type) != null) throw new IllegalArgumentException("Duplicate type " + id);
        }

        public MegastructureType get(MegastructureDef def) { return types.get(def.type()); }
    }
}

