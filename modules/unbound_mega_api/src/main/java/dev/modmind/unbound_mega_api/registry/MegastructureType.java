package dev.modmind.unbound_mega_api.registry;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** Lifecycle hooks invoked by the engine. Stage numbers start at one. */
public interface MegastructureType {
    ResourceLocation typeId();
    void onStageCompleted(MegaContext ctx, int newStage);
    default void tick(MegaContext ctx) {}
    List<TelemetryLine> describeTelemetry(MegaReadView view);
}
