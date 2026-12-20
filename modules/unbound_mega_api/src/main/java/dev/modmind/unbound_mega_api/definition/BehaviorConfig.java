package dev.modmind.unbound_mega_api.definition;

import java.util.List;

/** Declarative cycle parameters. An idle structure can have zero ticks and no outputs. */
public record BehaviorConfig(long energyPerCycle, int cycleTicks, List<WeightedOutput> outputs) {
    public BehaviorConfig {
        outputs = List.copyOf(outputs);
        if (energyPerCycle < 0 || cycleTicks < 0 || (cycleTicks == 0 && !outputs.isEmpty())) {
            throw new IllegalArgumentException("invalid cycle parameters");
        }
    }
}
