package dev.modmind.unbound_mega.core.type;

import dev.modmind.unbound_mega_api.definition.WeightedOutput;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;

public final class PlanetYields {
    private static final Map<ResourceLocation,List<ResourceLocation>> TABLES = new HashMap<>();
    private static final String EARTH = "minecraft:raw_iron minecraft:raw_copper minecraft:raw_gold minecraft:coal minecraft:redstone minecraft:lapis_lazuli minecraft:diamond minecraft:emerald";
    private static final List<ResourceLocation> FALLBACK = parse("raw_tetrataenite raw_osmiridium pallasite_olivine minecraft:raw_iron minecraft:raw_gold minecraft:diamond");
    static {
        put("earth", EARTH + " create:raw_zinc ae2:certus_quartz_crystal");
        put("moon", "raw_ilmenite selenite_shard");
        put("mercury", "raw_cinnabar raw_iridium");
        put("venus", "raw_galena bismuth_crystal sulfur");
        put("mars", "perchlorate_salt peridot");
        put("jupiter", "ammonia_crystal red_phosphorus peleite");
        put("saturn", "helium_pearl tholin_amber benzene_cocrystal phosphate_salt");
        put("uranus", "minecraft:diamond methane_crystal chevronite");
        put("neptune", "black_diamond superionic_shard captive_ice");
        put("ceres", "natron");
        put("europa", "minecraft:raw_copper raw_tetrataenite");
        put("io", "peleite sulfur");
        put("titan", "benzene_cocrystal");
        put("pluto", "heart_ice");
        put("haumea", "spin_crystal");
        put("sedna", "cryo_amber");
        put("pegasus", "raw_windbone");
        put("hespera", "chlorophyllite");
        put("thalassia", EARTH + " aquamarine raw_ironstone raw_peacock raw_electrum raw_pegmatite raw_pitch_shale");
        put("unbound_mega:nether_depths", "minecraft:quartz minecraft:raw_gold minecraft:ancient_debris minecraft:glowstone_dust ringwoodite raw_adamant salamander_crystal soul_marrow raw_wraith_iron raw_verdigris spore_gem raw_dense_iron sorrow_quartz raw_nucleite");
        put("unbound_mega:end_rift", "minecraft:end_stone minecraft:chorus_fruit minecraft:obsidian minecraft:ender_pearl condensed_void chorus_quartz resonant_shard lumen_dust hive_amber shulker_chitin charged_glass vapour_pearl lens_crystal iris_pigment");
    }
    private static ResourceLocation id(String name) { return ResourceLocation.parse(name.contains(":") ? name : "unbound:"+name); }
    private static List<ResourceLocation> parse(String names) { return Arrays.stream(names.split(" ")).map(PlanetYields::id).toList(); }
    private static void put(String name, String names) { TABLES.put(id(name), parse(names)); }
    public static List<ResourceLocation> pool(ResourceLocation target) {
        return TABLES.getOrDefault(switch (target.toString()) {
            case "minecraft:overworld" -> id("earth");
            case "unbound_mega:mantle_drill" -> id("unbound_mega:nether_depths");
            case "unbound_mega:wormhole_tap" -> id("unbound_mega:end_rift");
            default -> target;
        }, FALLBACK);
    }
    public static List<WeightedOutput> resolve(ResourceLocation target) {
        return pool(target).stream().filter(BuiltInRegistries.ITEM::containsKey).map(item -> new WeightedOutput(item,1,1)).toList();
    }
    public static int burst(int stage, int power) { return 256 + (int)Math.min(768L, Math.max(0L,(long)stage-1)*128 + Math.max(0,power)/25000); }
}
