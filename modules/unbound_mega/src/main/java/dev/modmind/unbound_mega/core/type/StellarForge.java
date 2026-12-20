package dev.modmind.unbound_mega.core.type;

import dev.modmind.unbound_mega_api.registry.TelemetryLine;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class StellarForge implements MegastructureType {
    public static final ResourceLocation ID = ResourceLocation.parse("unbound_mega:stellar_forge");
    @Override public boolean hasElevator(int stage) { return false; }

    public record Reading(boolean active, int recipes) {
        public List<TelemetryLine> describeTelemetry(int stage) {
            return List.of(new TelemetryLine("forge.stage", stage + "/3"),
                    new TelemetryLine("forge.active", active && stage > 0 ? "锻造中/Forging" : "待机/Idle"),
                    new TelemetryLine("forge.recipes", Integer.toString(recipes)));
        }

        public String journalText(int stage) {
            var lines = describeTelemetry(stage);
            return lines.get(0).value() + " · " + lines.get(1).value() + " · 配方/Recipes " + lines.get(2).value();
        }
    }
}
