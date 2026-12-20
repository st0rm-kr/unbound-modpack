package dev.modmind.unbound_mega.core.sound;

import dev.modmind.unbound_mega.ModMindEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Spatial sci-fi sound registry for Unbound Mega machines, megastructures, and orbital equipment.
 */
public final class MegaSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, ModMindEntry.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DYSON_BEAM_HUM = reg("dyson_beam_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASS_LAUNCHER_FIRE = reg("mass_launcher_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> MASS_LAUNCHER_CHARGE = reg("mass_launcher_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANTLE_DRILL_RUMBLE = reg("mantle_drill_rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TAP_PULSE = reg("rift_tap_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> STELLAR_FORGE_HUM = reg("stellar_forge_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARVESTER_CORE_HUM = reg("harvester_core_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> STRESS_TURBINE_HUM = reg("stress_turbine_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> PYLON_FIELD_HUM = reg("pylon_field_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEVATOR_HUM = reg("elevator_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> DROP_DISPATCH = reg("drop_dispatch");

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, path)));
    }

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }

    private MegaSounds() {}
}
