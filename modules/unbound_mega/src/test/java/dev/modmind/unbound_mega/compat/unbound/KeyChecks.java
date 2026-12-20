package dev.modmind.unbound_mega.compat.unbound;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class KeyChecks {
    public static boolean nativeKeys() {
        return UnboundAdapterImpl.journalKeys(ResourceLocation.parse("unbound:body/moon"))
                .equals(List.of("body/moon", "unbound:body/moon"))
                && UnboundAdapterImpl.journalKeys(ResourceLocation.parse("unbound:shipyard"))
                .equals(List.of("shipyard", "unbound:shipyard"))
                && UnboundAdapterImpl.journalKeys(ResourceLocation.parse("other:shipyard"))
                .equals(List.of("other:shipyard"));
    }
}
