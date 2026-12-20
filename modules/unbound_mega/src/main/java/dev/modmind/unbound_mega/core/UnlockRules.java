package dev.modmind.unbound_mega.core;

import dev.modmind.unbound_mega_api.compat.UnlockCondition;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import net.minecraft.resources.ResourceLocation;

/** Match direct events even if Unbound has not written the corresponding journal key yet. */
public final class UnlockRules {
    public enum Trigger { DISCOVERED, REACHED, LANDED, CONSTELLATION }

    private UnlockRules() {}

    public static boolean matches(MegastructureDef def, Trigger event, ResourceLocation id) {
        UnlockCondition rule = def.unlock();
        if (!"server_any_player".equals(rule.mode())) return false;
        boolean target = rule.target().equals(id);
        return switch (event) {
            case CONSTELLATION -> target && rule.condition().equals("constellation_completed");
            case DISCOVERED -> target && (rule.condition().equals("discovered") || rule.condition().equals("landed_or_discovered"));
            case REACHED -> target && (rule.condition().equals("reached") || rule.condition().equals("reached_or_landed"));
            case LANDED -> (target || (rule.target().equals(def.hostBody()) && def.hostDimension().equals(id)))
                    && (rule.condition().equals("landed") || rule.condition().equals("landed_or_discovered")
                    || rule.condition().equals("reached_or_landed"));
        };
    }
}
