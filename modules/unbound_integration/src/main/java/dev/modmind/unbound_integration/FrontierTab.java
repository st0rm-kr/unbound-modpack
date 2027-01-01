package dev.modmind.unbound_integration;

import dev.modmind.unbound_integration.motor.SingularityMotorRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

final class FrontierTab {
    static final String PATH = "unbound_frontier";
    private static final List<String> GROUPS = List.of("unbound_mega", "unbound_equipment");
    private static final List<String> FIRST = List.of("mass_launcher", "space_elevator_base",
            "space_elevator_terminal", "orbital_harvester_core", "orbital_drop_sender",
            "orbital_drop_receiver", "stellar_ray_receiver", "stellar_forge_core",
            "atmosphere_regulator", "stellar_scanner", "exo_refit_station");

    static List<ResourceLocation> contents(Set<ResourceLocation> ids) {
        var result = new ArrayList<ResourceLocation>();
        var journal = ResourceLocation.parse(PackJournal.ITEM);
        if (ids.contains(journal)) result.add(journal);
        var motor = ResourceLocation.parse(SingularityMotorRegistry.FULL_ID);
        if (ids.contains(motor)) result.add(motor);
        for (String group : GROUPS) {
            ids.stream().filter(id -> group.equals(id.getNamespace()))
                    .sorted(Comparator.comparingInt((ResourceLocation id) -> {
                        int index = FIRST.indexOf(id.getPath());
                        return index < 0 ? FIRST.size() : index;
                    }).thenComparing(ResourceLocation::getPath))
                    .forEach(result::add);
        }
        return result;
    }

    static void register(IEventBus bus) {
        var tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModMindEntry.MOD_ID);
        define(tabs::register);
        tabs.register(bus);
    }

    static void define(BiConsumer<String,Supplier<CreativeModeTab>> register) {
        register.accept(PATH, () -> CreativeModeTab.builder()
                .title(Component.translatable("tab.unbound_integration." + PATH))
                .icon(() -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(PackJournal.ITEM)).getDefaultInstance())
                .withTabsBefore(ResourceLocation.parse("unbound:flight"), ResourceLocation.parse("unbound:base"),
                        ResourceLocation.parse("unbound:parts"), ResourceLocation.parse("unbound:worlds"),
                        ResourceLocation.parse("unbound:decor"), ResourceLocation.parse("unbound:gear"))
                .displayItems((parameters, output) -> {
                    for (var id : contents(BuiltInRegistries.ITEM.keySet()))
                        BuiltInRegistries.ITEM.getOptional(id).ifPresent(output::accept);
                }).build());
    }
}
