package dev.modmind.unbound_mega.core.type;

import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import dev.modmind.unbound_mega_api.definition.WeightedOutput;
import net.minecraft.util.RandomSource;

public class OrbitalHarvester implements MegastructureType {
    @Override public boolean hasElevator(int stage) { return stage >= 1; }

    @Override
    public WeightedOutput harvest(MegastructureDef def, int stage, RandomSource random) {
        if (stage < def.stages().size()) return null;
        var outputs = def.behaviorConfig().outputs();
        long total = outputs.stream().mapToLong(WeightedOutput::weight).sum();
        long roll = (long) (random.nextDouble() * total);
        for (var output : outputs) if ((roll -= output.weight()) < 0) return output;
        return null;
    }
}
