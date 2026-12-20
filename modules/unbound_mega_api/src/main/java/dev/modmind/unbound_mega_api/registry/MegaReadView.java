package dev.modmind.unbound_mega_api.registry;

import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** View of global construction progress. Implementations must expose read-only material counts. */
public interface MegaReadView {
    MegastructureDef definition();
    boolean unlocked();
    int currentStage();
    Map<ResourceLocation, Long> deliveredMaterials();
}
