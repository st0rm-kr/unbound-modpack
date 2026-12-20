package dev.modmind.unbound_mega.core.type;

import dev.modmind.unbound_mega_api.compat.DysonPort;
import dev.modmind.unbound_mega_api.registry.TelemetryLine;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class DysonRing implements MegastructureType {
    public static final ResourceLocation ID = ResourceLocation.parse("unbound_mega:sun_dyson_ring");

    @Override public boolean hasElevator(int stage) { return false; }

    public record Reading(int stage, long sails, long nodes, int power) {
        public List<TelemetryLine> describeTelemetry() {
            return List.of(new TelemetryLine("dyson.stage", stage + "/3"),
                    new TelemetryLine("dyson.sails", Long.toString(sails)),
                    new TelemetryLine("dyson.nodes", Long.toString(nodes)),
                    new TelemetryLine("dyson.power", power + " FE/t"));
        }

        // Journal v1 has no argument array. Its translation lookup displays unknown keys verbatim.
        public String journalText() {
            var lines = describeTelemetry();
            return "T" + lines.get(0).value() + " · 帆/Sails " + lines.get(1).value()
                    + " · 节点/Nodes " + lines.get(2).value() + " · " + lines.get(3).value();
        }
    }

    public static Reading read(int stage, DysonPort port) {
        long sails = port == null ? 0 : Math.max(0, port.solarSails());
        long nodes = port == null ? 0 : Math.max(0, port.nodeProgress(ID));
        int base = switch (stage) { case 0 -> 0; case 1 -> 500000; case 2 -> 2500000; default -> 12000000; };
        long bonus = 1200L * Math.min(Integer.MAX_VALUE, sails) + 15000L * Math.min(Integer.MAX_VALUE, nodes);
        int power = (int)Math.min(Integer.MAX_VALUE, base + bonus);
        return new Reading(stage, sails, nodes, power);
    }
}
