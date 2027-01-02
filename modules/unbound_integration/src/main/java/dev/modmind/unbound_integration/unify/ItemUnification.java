package dev.modmind.unbound_integration.unify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * Single source of truth for UNBOUND modpack item unification across all 295 mods
 * (raw baking/cooking ingredients, crops, seeds, fruits, dairy, seafood, meats,
 * industrial metals, and duplicate storage crates/bags; distinct finished dishes/drinks
 * are preserved for Spice of Life: Carrot Edition variety).
 */
public final class ItemUnification {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Set<String> INPUT_KEYS = Set.of(
            "ingredient", "ingredients", "key", "input", "inputs",
            "addition", "base", "template", "sequence", "list",
            "bait_item", "carcass"
    );

    private static final Set<String> OUTPUT_KEYS = Set.of(
            "result", "results", "output", "outputs", "primary"
    );

    public static final Map<String, String> INPUT_TO_TAG;
    public static final Map<String, String> OUTPUT_TO_CANONICAL;
    public static final Map<ResourceLocation, ResourceLocation> DROP_TO_CANONICAL;

    static {
        Map<String, String> inputTag = new LinkedHashMap<>();
        Map<String, String> outputCanon = new LinkedHashMap<>();

        // ===== 1. Baking, Dairy, Condiments & Core Cooking Ingredients =====
        unify(inputTag, outputCanon, "c:doughs/wheat", "farmersdelight:wheat_dough",
                List.of("create:dough", "refurbished_furniture:dough", "farm_and_charm:dough"));
        // Keep kaleidoscope_cookery:raw_dough tagOnly to preserve its hand-pulled noodle mechanic
        tagOnly(inputTag, "c:doughs/wheat", List.of("kaleidoscope_cookery:raw_dough"));
        unify(inputTag, outputCanon, "c:doughs/sweet", "bakery:sweet_dough",
                List.of("bakeries:sweet_dough"));
        unify(inputTag, outputCanon, "c:doughs/salted", "bakeries:salted_dough",
                List.of("ratatouille:salty_dough"));
        unify(inputTag, outputCanon, "c:flours/wheat", "create:wheat_flour",
                List.of("hearthandharvest:flour", "refurbished_furniture:wheat_flour",
                        "bakeries:flour", "bountifulfares:flour", "farm_and_charm:flour",
                        "gan_delight_reborn:flour", "kaleidoscope_cookery:flour"));
        unify(inputTag, outputCanon, "c:salts", "hearthandharvest:salt",
                List.of("culturaldelights:salt", "hybrid_delights:salt", "refurbished_furniture:sea_salt",
                        "bakeries:salt", "expandeddelight:salt", "gan_delight_reborn:salt",
                        "kaleidoscope_chinesefood:salt", "ratatouille:salt", "vintagedelight:salt",
                        "vintagedelight:salt_dust", "meadow:alpine_salt"));
        unify(inputTag, outputCanon, "c:storage_blocks/salt", "hearthandharvest:salt_block",
                List.of("culturaldelights:salt_block", "vintagedelight:salt_block", "bakeries:raw_salt_block"));
        unify(inputTag, outputCanon, "c:buckets/salt", "vintagedelight:salt_bucket",
                List.of("kaleidoscope_chinesefood:salt_bucket"));
        unify(inputTag, outputCanon, "c:foods/butter", "hearthandharvest:butter",
                List.of("culturaldelights:butter", "create_biotech:butter",
                        "farm_and_charm:butter", "youkaishomecoming:butter", "bakeries:butter_cube"));
        unify(inputTag, outputCanon, "c:foods/cheese", "hearthandharvest:cheese_slice",
                List.of("culturaldelights:cheese_wedge", "refurbished_furniture:cheese",
                        "expandeddelight:cheese_slice", "meadow:cheese_slice",
                        "vintagedelight:cheese_slice", "bakeries:cheese_cube"));
        tagOnly(inputTag, "c:foods/cheese", List.of("brewinandchewin:flaxen_cheese_wedge"));
        unify(inputTag, outputCanon, "c:foods/cheese_wheel", "hearthandharvest:cheese_wheel",
                List.of("culturaldelights:cheese_wheel", "expandeddelight:cheese_wheel",
                        "meadow:cheese_wheel", "vintagedelight:cheese_wheel"));
        unify(inputTag, outputCanon, "c:foods/goat_cheese", "hearthandharvest:goat_cheese_slice",
                List.of("expandeddelight:goat_cheese_slice", "meadow:goat_cheese_slice"));
        unify(inputTag, outputCanon, "c:foods/goat_cheese_wheel", "hearthandharvest:goat_cheese_wheel",
                List.of("expandeddelight:goat_cheese_wheel", "meadow:goat_cheese_wheel"));
        unify(inputTag, outputCanon, "c:foods/milk_bottle", "farmersdelight:milk_bottle",
                List.of("neapolitan:milk_bottle", "bakeries:bottle_milk"));
        unify(inputTag, outputCanon, "c:foods/goat_milk_bottle", "hearthandharvest:goat_milk_bottle",
                List.of("expandeddelight:goat_milk_bottle"));
        unify(inputTag, outputCanon, "c:buckets/goat_milk", "hearthandharvest:goat_milk_bucket",
                List.of("expandeddelight:goat_milk_bucket"));
        unify(inputTag, outputCanon, "c:foods/cooking_oil", "hearthandharvest:cooking_oil",
                List.of("culturaldelights:cooking_oil", "rusticdelight:cooking_oil",
                        "hybrid_delights:sunflower_oil", "bakeries:olive_oil",
                        "gan_delight_reborn:cook_oil"));
        unify(inputTag, outputCanon, "c:foods/vinegar", "culturaldelights:vinegar",
                List.of("dumplings_delight:vinegar", "gan_delight_reborn:vinegar",
                        "kaleidoscope_tavern:vinegar", "vintagedelight:vinegar_bottle"));
        unify(inputTag, outputCanon, "c:foods/soy_sauce", "youkaishomecoming:soy_sauce_bottle",
                List.of("gan_delight_reborn:soy_sauce"));
        unify(inputTag, outputCanon, "c:foods/fish_sauce", "ubesdelight:fish_sauce_bottle",
                List.of("muffins_thaidelight:fish_sauce_bottle"));
        unify(inputTag, outputCanon, "c:foods/chocolate", "create:bar_of_chocolate",
                List.of("hearthandharvest:chocolate_bar", "neapolitan:chocolate_bar"));
        unify(inputTag, outputCanon, "c:foods/cocoa_powder", "ratatouille:cocoa_powder",
                List.of("bakeries:cocoa_powder"));
        unify(inputTag, outputCanon, "c:foods/batter", "hearthandharvest:batter",
                List.of("rusticdelight:batter"));
        unify(inputTag, outputCanon, "c:foods/cake_base", "createaddition:cake_base",
                List.of("bakeries:cake_base", "ratatouille:cake_base"));
        unify(inputTag, outputCanon, "c:foods/yeast", "farm_and_charm:yeast",
                List.of("gan_delight_reborn:yeast"));
        unify(inputTag, outputCanon, "c:foods/ice_cubes", "neapolitan:ice_cubes",
                List.of("bakeries:ice_cubes", "youkaishomecoming:ice_cube"));
        unify(inputTag, outputCanon, "c:foods/peanut_butter", "hearthandharvest:peanut_butter",
                List.of("expandeddelight:peanut_butter"));
        unify(inputTag, outputCanon, "c:foods/roasted_peanut", "hearthandharvest:roasted_peanuts",
                List.of("vintagedelight:roasted_peanut"));
        unify(inputTag, outputCanon, "c:foods/cinnamon", "culturaldelights:cinnamon",
                List.of("expandeddelight:cinnamon"));
        unify(inputTag, outputCanon, "c:foods/tofu", "youkaishomecoming:tofu",
                List.of("culturaldelights:tofu", "gan_delight_reborn:tofu"));
        unify(inputTag, outputCanon, "c:foods/brine", "hearthandharvest:brine_bottle",
                List.of("hybrid_delights:brine_bottle"));
        unify(inputTag, outputCanon, "c:buckets/brine", "hearthandharvest:brine_bucket",
                List.of("hybrid_aquatic:brine_bucket", "bakeries:salt_water_bucket"));
        unify(inputTag, outputCanon, "c:foods/pepper_powder", "mynethersdelight:pepper_powder",
                List.of("barbequesdelight:pepper_powder", "gan_delight_reborn:black_pepper"));
        unify(inputTag, outputCanon, "c:foods/bread_slice", "mynethersdelight:slices_of_bread",
                List.of("refurbished_furniture:bread_slice", "moredelight:bread_slice"));
        unify(inputTag, outputCanon, "c:foods/raw_pasta", "farmersdelight:raw_pasta",
                List.of("farm_and_charm:raw_pasta"));
        tagOnly(inputTag, "c:foods/raw_pasta", List.of("kaleidoscope_cookery:raw_noodles"));
        unify(inputTag, outputCanon, "c:foods/cooked_rice", "farmersdelight:cooked_rice",
                List.of("kaleidoscope_cookery:cooked_rice"));
        unify(inputTag, outputCanon, "c:foods/fried_egg", "farmersdelight:fried_egg",
                List.of("cuisinedelight:fried_egg", "kaleidoscope_cookery:fried_egg",
                        "bountifulfares:cooked_egg", "naturalist:cooked_egg"));
        unify(inputTag, outputCanon, "c:eggs/duck", "naturalist:duck_egg",
                List.of("gan_delight_reborn:duck_eggs"));
        unify(inputTag, outputCanon, "c:foods/salted_egg", "kaleidoscope_chinesefood:salted_egg",
                List.of("gan_delight_reborn:salted_egg"));
        unify(inputTag, outputCanon, "c:foods/century_egg", "kaleidoscope_chinesefood:century_egg",
                List.of("vintagedelight:century_egg"));
        unify(inputTag, outputCanon, "c:foods/water_cup", "minersdelight:water_cup",
                List.of("bountifulfares:water_cup"));

        // ===== 2. Crops, Vegetables, Fruits, Coffee/Tea & Seeds =====
        // Corn -> Cultural Delights (unifies 5 corn mods!)
        unify(inputTag, outputCanon, "c:crops/corn", "culturaldelights:corn_cob",
                List.of("hearthandharvest:corn", "corn_delight:corn", "farm_and_charm:corn", "bountifulfares:maize"));
        unify(inputTag, outputCanon, "c:seeds/corn", "culturaldelights:corn_kernels",
                List.of("hearthandharvest:corn_kernels", "corn_delight:corn_seeds",
                        "farm_and_charm:kernels", "bountifulfares:maize_seeds"));
        tagOnly(inputTag, "c:foods/tortilla",
                List.of("culturaldelights:tortilla", "hearthandharvest:tortilla", "corn_delight:tortilla"));

        // Core Farmer's Delight crops unified across Farm & Charm / Kaleidoscope / Bakeries
        unify(inputTag, outputCanon, "c:crops/tomato", "farmersdelight:tomato",
                List.of("bakeries:tomato", "farm_and_charm:tomato", "kaleidoscope_cookery:tomato"));
        unify(inputTag, outputCanon, "c:seeds/tomato", "farmersdelight:tomato_seeds",
                List.of("farm_and_charm:tomato_seeds", "kaleidoscope_cookery:tomato_seed"));
        unify(inputTag, outputCanon, "c:foods/rotten_tomato", "farmersdelight:rotten_tomato",
                List.of("farm_and_charm:rotten_tomato"));
        unify(inputTag, outputCanon, "c:crops/onion", "farmersdelight:onion",
                List.of("farm_and_charm:onion"));
        unify(inputTag, outputCanon, "c:crops/rice", "farmersdelight:rice",
                List.of("kaleidoscope_cookery:rice"));
        unify(inputTag, outputCanon, "c:crops/rice_panicle", "farmersdelight:rice_panicle",
                List.of("kaleidoscope_cookery:rice_panicle"));

        // Vegetables, Herbs & Spices
        unify(inputTag, outputCanon, "c:crops/cucumber", "culturaldelights:cucumber",
                List.of("vintagedelight:cucumber", "gan_delight_reborn:cucumber"));
        unify(inputTag, outputCanon, "c:seeds/cucumber", "culturaldelights:cucumber_seeds",
                List.of("vintagedelight:cucumber_seeds"));
        unify(inputTag, outputCanon, "c:crops/eggplant", "culturaldelights:eggplant",
                List.of("dumplings_delight:eggplant", "kaleidoscope_chinesefood:eggplant"));
        unify(inputTag, outputCanon, "c:seeds/eggplant", "culturaldelights:eggplant_seeds",
                List.of("dumplings_delight:eggplant_seeds", "kaleidoscope_chinesefood:eggplant_seed"));
        unify(inputTag, outputCanon, "c:crops/lettuce", "kaleidoscope_cookery:lettuce",
                List.of("farm_and_charm:lettuce"));
        unify(inputTag, outputCanon, "c:seeds/lettuce", "kaleidoscope_cookery:lettuce_seed",
                List.of("farm_and_charm:lettuce_seeds"));
        unify(inputTag, outputCanon, "c:crops/celery", "dumplings_delight:celery",
                List.of("gan_delight_reborn:celery"));
        unify(inputTag, outputCanon, "c:crops/garlic", "dumplings_delight:garlic",
                List.of("ubesdelight:garlic", "gan_delight_reborn:garlic"));
        unify(inputTag, outputCanon, "c:crops/garlic_chive", "dumplings_delight:garlic_chive",
                List.of("gan_delight_reborn:chives"));
        unify(inputTag, outputCanon, "c:crops/ginger", "ubesdelight:ginger",
                List.of("gan_delight_reborn:ginger"));
        unify(inputTag, outputCanon, "c:crops/chili_pepper", "kaleidoscope_cookery:red_chili",
                List.of("expandeddelight:chili_pepper", "gan_delight_reborn:chilli_pepper",
                        "muffins_thaidelight:pepper"));
        unify(inputTag, outputCanon, "c:crops/green_chili", "kaleidoscope_cookery:green_chili",
                List.of("gan_delight_reborn:green_peppers"));
        unify(inputTag, outputCanon, "c:seeds/chili_pepper", "kaleidoscope_cookery:chili_seed",
                List.of("expandeddelight:chili_pepper_seeds", "muffins_thaidelight:pepper_seeds"));
        unify(inputTag, outputCanon, "c:crops/green_onion", "dumplings_delight:greenonion",
                List.of("gan_delight_reborn:scallion"));
        unify(inputTag, outputCanon, "c:crops/peanut", "hearthandharvest:peanut",
                List.of("expandeddelight:peanut", "vintagedelight:peanut", "gan_delight_reborn:peanut"));
        unify(inputTag, outputCanon, "c:crops/soybean", "youkaishomecoming:soybean",
                List.of("gan_delight_reborn:soya_bean"));
        unify(inputTag, outputCanon, "c:crops/adzuki_bean", "neapolitan:adzuki_beans",
                List.of("youkaishomecoming:redbean"));
        unify(inputTag, outputCanon, "c:crops/sweet_potato", "expandeddelight:sweet_potato",
                List.of("gan_delight_reborn:sweet_potato"));
        unify(inputTag, outputCanon, "c:foods/baked_sweet_potato", "expandeddelight:baked_sweet_potato",
                List.of("gan_delight_reborn:cooked_sweet_potato"));
        unify(inputTag, outputCanon, "c:crops/bamboo_shoot", "muffins_thaidelight:bamboo_shoot",
                List.of("gan_delight_reborn:bambooshootitem"));
        unify(inputTag, outputCanon, "c:crops/mint", "neapolitan:mint_leaves",
                List.of("culturaldelights:mint"));
        unify(inputTag, outputCanon, "c:crops/oat", "vintagedelight:oat",
                List.of("farm_and_charm:oat"));
        unify(inputTag, outputCanon, "c:seeds/oat", "vintagedelight:oat_seeds",
                List.of("farm_and_charm:oat_seeds"));
        unify(inputTag, outputCanon, "c:crops/taro", "bakeries:taro",
                List.of("gan_delight_reborn:taro"));
        unify(inputTag, outputCanon, "c:foods/cooked_taro", "bakeries:cooked_taro",
                List.of("gan_delight_reborn:cooked_taro"));
        unify(inputTag, outputCanon, "c:crops/cotton", "hearthandharvest:cotton",
                List.of("rusticdelight:cotton_boll"));
        unify(inputTag, outputCanon, "c:seeds/cotton", "hearthandharvest:cotton_seeds",
                List.of("rusticdelight:cotton_seeds"));

        // Fruits & Berries
        unify(inputTag, outputCanon, "c:fruits/coconut", "crabbersdelight:coconut",
                List.of("beachparty:coconut", "bountifulfares:coconut", "muffins_thaidelight:coconut"));
        unify(inputTag, outputCanon, "c:foods/coconut_half", "crabbersdelight:coconut_halve",
                List.of("bountifulfares:coconut_half"));
        unify(inputTag, outputCanon, "c:foods/coconut_milk", "bountifulfares:coconut_milk_bottle",
                List.of("muffins_thaidelight:coconut_milk_bottle", "crabbersdelight:coconut_milk"));
        unify(inputTag, outputCanon, "c:fruits/lemon", "fruitsdelight:lemon",
                List.of("bountifulfares:lemon", "culturaldelights:lemon"));
        unify(inputTag, outputCanon, "c:fruits/orange", "fruitsdelight:orange",
                List.of("bountifulfares:orange"));
        unify(inputTag, outputCanon, "c:fruits/mango", "fruitsdelight:mango",
                List.of("muffins_thaidelight:mango"));
        unify(inputTag, outputCanon, "c:fruits/durian", "fruitsdelight:durian",
                List.of("muffins_thaidelight:durian"));
        unify(inputTag, outputCanon, "c:fruits/cherry", "vinery:cherry",
                List.of("hearthandharvest:cherry"));
        unify(inputTag, outputCanon, "c:fruits/blueberry", "fruitsdelight:blueberry",
                List.of("hearthandharvest:blueberries"));
        unify(inputTag, outputCanon, "c:fruits/cranberry", "fruitsdelight:cranberry",
                List.of("expandeddelight:cranberries"));
        unify(inputTag, outputCanon, "c:fruits/strawberry", "neapolitan:strawberries",
                List.of("farm_and_charm:strawberry"));
        unify(inputTag, outputCanon, "c:seeds/strawberry", "neapolitan:strawberry_pips",
                List.of("farm_and_charm:strawberry_seeds"));
        unify(inputTag, outputCanon, "c:fruits/red_grape", "vinery:red_grape",
                List.of("hearthandharvest:red_grapes", "kaleidoscope_tavern:grape"));
        unify(inputTag, outputCanon, "c:fruits/white_grape", "vinery:white_grape",
                List.of("hearthandharvest:green_grapes", "kaleidoscope_tavern:green_grape"));

        // Coffee & Tea
        unify(inputTag, outputCanon, "c:crops/coffee_beans", "farmersrespite:coffee_beans",
                List.of("createcafe:coffee_beans", "herbalbrews:coffee_beans",
                        "rusticdelight:coffee_beans", "youkaishomecoming:coffee_beans",
                        "bakeries:raw_coffee_bean"));
        unify(inputTag, outputCanon, "c:crops/coffee_berries", "farmersrespite:coffee_berries",
                List.of("youkaishomecoming:coffee_berries", "createcafe:coffee_fruit"));
        unify(inputTag, outputCanon, "c:foods/roasted_coffee_beans", "rusticdelight:roasted_coffee_beans",
                List.of("createcafe:roasted_coffee_beans", "bakeries:coffee_bean"));
        unify(inputTag, outputCanon, "c:foods/coffee_grounds", "youkaishomecoming:coffee_powder",
                List.of("createcafe:coffee_grounds", "bakeries:ground_coffee"));
        unify(inputTag, outputCanon, "c:seeds/tea", "farmersrespite:tea_seeds",
                List.of("youkaishomecoming:tea_seeds", "kaleidoscope_cookery:tea_seed"));
        unify(inputTag, outputCanon, "c:tea_leaves/green", "farmersrespite:green_tea_leaves",
                List.of("herbalbrews:green_tea_leaf", "youkaishomecoming:green_tea_leaves"));
        unify(inputTag, outputCanon, "c:tea_leaves/black", "farmersrespite:black_tea_leaves",
                List.of("youkaishomecoming:black_tea_leaves"));
        unify(inputTag, outputCanon, "c:tea_leaves/fresh", "youkaishomecoming:tea_leaves",
                List.of("bountifulfares:tea_leaves", "kaleidoscope_cookery:fresh_tea_leaves"));
        unify(inputTag, outputCanon, "c:tea_leaves/dried", "kaleidoscope_cookery:dried_tea_leaves",
                List.of("bountifulfares:dried_tea_leaves"));

        // Rope: tag-only interop (distinct planting/block mechanics preserved)
        tagOnly(inputTag, "c:ropes", List.of("farmersdelight:rope", "supplementaries:rope", "farm_and_charm:rope"));

        // ===== 3. Seafood & Meat Ingredients =====
        unify(inputTag, outputCanon, "c:foods/raw_bacon", "farmersdelight:bacon",
                List.of("farm_and_charm:bacon", "gan_delight_reborn:bacon"));
        unify(inputTag, outputCanon, "c:foods/cooked_bacon", "farmersdelight:cooked_bacon",
                List.of("farm_and_charm:cooked_bacon"));
        unify(inputTag, outputCanon, "c:foods/minced_beef", "farmersdelight:minced_beef",
                List.of("farm_and_charm:minced_beef", "butchercraft:ground_beef"));
        unify(inputTag, outputCanon, "c:foods/minced_pork", "butchercraft:ground_pork",
                List.of("luncheonmeatsdelight:minced_pork"));
        unify(inputTag, outputCanon, "c:foods/raw_mutton_chops", "farmersdelight:mutton_chops",
                List.of("kaleidoscope_cookery:raw_lamb_chops"));
        unify(inputTag, outputCanon, "c:foods/cooked_mutton_chops", "farmersdelight:cooked_mutton_chops",
                List.of("kaleidoscope_cookery:cooked_lamb_chops"));
        unify(inputTag, outputCanon, "c:foods/sausage_casing", "butchercraft:casing",
                List.of("ratatouille:sausage_casing"));
        unify(inputTag, outputCanon, "c:foods/raw_sausage", "hearthandharvest:raw_sausage",
                List.of("culturaldelights:raw_sausage", "ratatouille:raw_sausage", "butchercraft:sausage"));
        unify(inputTag, outputCanon, "c:foods/cooked_sausage", "hearthandharvest:cooked_sausage",
                List.of("culturaldelights:cooked_sausage", "butchercraft:cooked_sausage", "ratatouille:sausage"));
        unify(inputTag, outputCanon, "c:foods/jerky", "hearthandharvest:jerky",
                List.of("brewinandchewin:jerky"));
        unify(inputTag, outputCanon, "c:foods/raw_duck", "naturalist:duck",
                List.of("gan_delight_reborn:raw_duck"));
        unify(inputTag, outputCanon, "c:foods/cooked_duck", "naturalist:cooked_duck",
                List.of("gan_delight_reborn:cooked_duck"));
        unify(inputTag, outputCanon, "c:foods/fat", "butchercraft:fat",
                List.of("naturalist:fat"));
        unify(inputTag, outputCanon, "c:foods/lard", "butchercraft:lard",
                List.of("kaleidoscope_cookery:oil"));
        unify(inputTag, outputCanon, "c:foods/tripe", "butchercraft:tripe",
                List.of("gan_delight_reborn:tripe"));
        unify(inputTag, outputCanon, "c:foods/raw_crab", "crabbersdelight:crab",
                List.of("hybrid_aquatic:raw_crab", "naturalist:crab", "naturalist:crab_meat"));
        unify(inputTag, outputCanon, "c:foods/cooked_crab", "crabbersdelight:cooked_crab",
                List.of("hybrid_aquatic:cooked_crab", "naturalist:cooked_crab_meat"));
        unify(inputTag, outputCanon, "c:foods/raw_shrimp", "crabbersdelight:shrimp",
                List.of("hybrid_aquatic:raw_shrimp", "gan_delight_reborn:shrimp"));
        unify(inputTag, outputCanon, "c:foods/cooked_shrimp", "crabbersdelight:cooked_shrimp",
                List.of("hybrid_aquatic:cooked_shrimp"));
        tagOnly(inputTag, "c:foods/clam", List.of("crabbersdelight:clam", "crittersandcompanions:clam", "hybrid_aquatic:clam"));
        unify(inputTag, outputCanon, "c:foods/raw_clam", "crabbersdelight:raw_clam_meat",
                List.of("naturalist:clam_meat"));
        unify(inputTag, outputCanon, "c:foods/cooked_clam", "crabbersdelight:cooked_clam_meat",
                List.of("naturalist:cooked_clam_meat", "hybrid_aquatic:cooked_clam"));
        unify(inputTag, outputCanon, "c:foods/raw_pufferfish_slice", "crabbersdelight:pufferfish_slice",
                List.of("hybrid_delights:pufferfish_slice"));
        unify(inputTag, outputCanon, "c:foods/cooked_pufferfish_slice", "crabbersdelight:cooked_pufferfish_slice",
                List.of("hybrid_delights:cooked_pufferfish_slice"));
        unify(inputTag, outputCanon, "c:foods/raw_squid_tentacles", "crabbersdelight:raw_squid_tentacles",
                List.of("hybrid_aquatic:raw_tentacle", "oceansdelight:tentacles", "minersdelight:tentacles"));
        tagOnly(inputTag, "c:foods/raw_squid", List.of("culturaldelights:squid", "minersdelight:squid"));
        tagOnly(inputTag, "c:foods/glow_squid", List.of("culturaldelights:glow_squid", "minersdelight:glow_squid"));
        unify(inputTag, outputCanon, "c:foods/cooked_squid_tentacles", "crabbersdelight:cooked_squid_tentacles",
                List.of("hybrid_aquatic:cooked_tentacle"));
        tagOnly(inputTag, "c:foods/cooked_squid_tentacles", List.of("minersdelight:baked_tentacles"));
        tagOnly(inputTag, "c:foods/cooked_squid", List.of("culturaldelights:cooked_squid", "minersdelight:baked_squid"));
        unify(inputTag, outputCanon, "c:foods/calamari", "culturaldelights:raw_calamari",
                List.of("rusticdelight:calamari", "dumplings_delight:calamari"));
        tagOnly(inputTag, "c:foods/calamari", List.of("oceansdelight:squid_rings"));
        unify(inputTag, outputCanon, "c:foods/cooked_calamari", "culturaldelights:cooked_calamari",
                List.of("rusticdelight:cooked_calamari"));
        tagOnly(inputTag, "c:foods/raw_lobster", List.of("hybrid_aquatic:raw_lobster", "crabbersdelight:clawster"));
        tagOnly(inputTag, "c:foods/cooked_lobster", List.of("hybrid_aquatic:cooked_lobster", "crabbersdelight:cooked_clawster"));
        unify(inputTag, outputCanon, "c:gems/pearl", "hybrid_aquatic:pearl",
                List.of("crabbersdelight:pearl", "crittersandcompanions:pearl"));
        unify(inputTag, outputCanon, "c:storage_blocks/pearl", "hybrid_aquatic:pearl_block",
                List.of("crabbersdelight:pearl_block"));
        tagOnly(inputTag, "c:foods/anglerfish", List.of("hybrid_aquatic:anglerfish", "naturalist:anglerfish"));
        tagOnly(inputTag, "c:foods/piranha", List.of("hybrid_aquatic:piranha", "naturalist:piranha"));
        tagOnly(inputTag, "c:foods/blobfish", List.of("hybrid_aquatic:blobfish", "naturalist:blobfish"));

        // Preserved finished-food & snack tagOnly interop (protects Spice of Life: Carrot Edition variety!)
        tagOnly(inputTag, "c:foods/popcorn", List.of(
                "corn_delight:popcorn", "culturaldelights:popcorn", "hearthandharvest:popcorn", "bountifulfares:popped_maize"));
        tagOnly(inputTag, "c:foods/pickle", List.of("culturaldelights:pickle", "vintagedelight:pickle"));
        tagOnly(inputTag, "c:foods/pickled_onion", List.of("hearthandharvest:pickled_onions", "vintagedelight:pickled_onion"));
        tagOnly(inputTag, "c:foods/pickled_beetroot", List.of(
                "hearthandharvest:pickled_beetroots", "vintagedelight:pickled_beetroot", "bountifulfares:pickled_beetroot"));
        tagOnly(inputTag, "c:foods/salted_cod", List.of("hybrid_delights:salted_cod", "vintagedelight:salted_cod"));
        tagOnly(inputTag, "c:foods/salted_salmon", List.of("hybrid_delights:salted_salmon", "vintagedelight:salted_salmon"));
        tagOnly(inputTag, "c:foods/tortilla_chips", List.of("culturaldelights:tortilla_chips", "corn_delight:tortilla_chip"));

        // ===== 4. Industrial Metals, Plates, Minerals, Rods & Crafting Materials =====
        unify(inputTag, outputCanon, "c:plates/zinc", "createaddition:zinc_sheet",
                List.of("create_biotech:zinc_sheet", "createcasing:zinc_sheet"));
        unify(inputTag, outputCanon, "c:plates/copper", "create:copper_sheet",
                List.of("superbwarfare:copper_plate", "unbound:copper_sheet"));
        unify(inputTag, outputCanon, "c:ingots/steel", "superbwarfare:steel_ingot",
                List.of("createbigcannons:steel_ingot"));
        unify(inputTag, outputCanon, "c:storage_blocks/steel", "superbwarfare:steel_block",
                List.of("createbigcannons:steel_block"));
        unify(inputTag, outputCanon, "c:dusts/iron", "unbound:iron_dust",
                List.of("superbwarfare:iron_powder"));
        unify(inputTag, outputCanon, "c:ingots/lead", "unbound:lead_ingot",
                List.of("superbwarfare:lead_ingot"));
        unify(inputTag, outputCanon, "c:storage_blocks/lead", "unbound:lead_block",
                List.of("superbwarfare:lead_block"));
        unify(inputTag, outputCanon, "c:raw_materials/lead", "unbound:raw_galena",
                List.of("superbwarfare:galena"));
        unify(inputTag, outputCanon, "c:storage_blocks/raw_lead", "unbound:raw_galena_block",
                List.of("superbwarfare:raw_galena_block"));
        unify(inputTag, outputCanon, "c:ingots/titanium", "unbound:titanium_ingot",
                List.of("createcybernetics:titaniumingot"));
        unify(inputTag, outputCanon, "c:storage_blocks/titanium", "unbound:titanium_block",
                List.of("createcybernetics:titanium_block"));
        unify(inputTag, outputCanon, "c:raw_materials/titanium", "unbound:raw_ilmenite",
                List.of("createcybernetics:rawtitanium"));
        unify(inputTag, outputCanon, "c:storage_blocks/raw_titanium", "unbound:raw_ilmenite_block",
                List.of("createcybernetics:raw_titanium_block"));
        unify(inputTag, outputCanon, "c:dusts/sulfur", "unbound:sulfur",
                List.of("hybrid_aquatic:sulfur"));

        // Tag-only interop for materials with distinct crafting roles
        tagOnly(inputTag, "c:cuttlebones", List.of("hybrid_aquatic:cuttlebone", "unbound:cuttlebone"));
        tagOnly(inputTag, "c:ices/dry", List.of("powah:dry_ice", "unbound:dry_ice"));
        tagOnly(inputTag, "c:storage_blocks/uraninite", List.of("powah:uraninite_block", "unbound:uraninite_block"));
        tagOnly(inputTag, "c:stones/limestone", List.of("create:limestone", "meadow:limestone"));
        tagOnly(inputTag, "c:storage_blocks/straw", List.of("farmersdelight:straw_bale", "kaleidoscope_cookery:straw_block"));
        tagOnly(inputTag, "c:soaps", List.of("supplementaries:soap", "butchercraft:soap"));
        // Distinct world fluid blocks (Create liquid honey vs Bumblezone climbable honey fluid); interop via tagOnly
        tagOnly(inputTag, "c:buckets/honey", List.of("create:honey_bucket", "the_bumblezone:honey_bucket"));
        // Distinct rice wine drinks (protects Spice of Life variety) while allowing both in all cooking recipes
        tagOnly(inputTag, "c:drinks/rice_wine", List.of("brewinandchewin:rice_wine", "gan_delight_reborn:sweet_wine"));

        // ===== 5. Duplicate Storage Crates, Bags & Bales (Resolves 35 Exact 3x3 Collisions) =====
        unify(inputTag, outputCanon, "c:storage_blocks/garlic", "dumplings_delight:garlic_crate",
                List.of("ubesdelight:garlic_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/eggplant", "culturaldelights:eggplant_crate",
                List.of("dumplings_delight:eggplant_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/cucumber", "culturaldelights:cucumber_crate",
                List.of("vintagedelight:cucumber_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/corn", "culturaldelights:corn_cob_crate",
                List.of("corn_delight:corn_crate", "hearthandharvest:corn_crate", "farm_and_charm:corn_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/corn_kernels", "hearthandharvest:corn_kernel_bag",
                List.of("corn_delight:corn_kernel_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/peanut", "hearthandharvest:peanut_crate",
                List.of("vintagedelight:peanut_crate", "cratedelight:peanut_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/oat", "vintagedelight:oat_bale",
                List.of("farm_and_charm:oat_ball"));
        unify(inputTag, outputCanon, "c:storage_blocks/cotton", "hearthandharvest:cotton_bale",
                List.of("rusticdelight:cotton_boll_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/flour", "hearthandharvest:flour_bag",
                List.of("farm_and_charm:flour_bag", "bakeries:flour_bag", "bountifulfares:flour_block"));
        unify(inputTag, outputCanon, "c:storage_blocks/salt_bag", "hearthandharvest:salt_bag",
                List.of("cratedelight:salt_bag", "expandeddelight:salt_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/coffee_beans", "farmersrespite:coffee_beans_sack",
                List.of("rusticdelight:coffee_beans_bag", "youkaishomecoming:coffee_bean_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/onion", "farmersdelight:onion_crate",
                List.of("farm_and_charm:onion_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/tomato", "farmersdelight:tomato_crate",
                List.of("farm_and_charm:tomato_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/rotten_tomato", "hearthandharvest:rotten_tomato_crate",
                List.of("dungeonsdelight:rotten_tomato_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/carrot", "farmersdelight:carrot_crate",
                List.of("cratedelight:carrot_crate", "farm_and_charm:carrot_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/potato", "farmersdelight:potato_crate",
                List.of("cratedelight:potato_crate", "farm_and_charm:potato_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/beetroot", "farmersdelight:beetroot_crate",
                List.of("cratedelight:beetroot_crate", "farm_and_charm:beetroot_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/poisonous_potato", "hearthandharvest:poisonous_potato_crate",
                List.of("cratedelight:poisonous_potato_crate", "dungeonsdelight:poisonous_potato_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/apple", "fruitsdelight:apple_crate",
                List.of("cratedelight:apple_crate", "hearthandharvest:apple_crate",
                        "vinery:apple_bag", "bountifulfares:apple_block"));
        unify(inputTag, outputCanon, "c:storage_blocks/golden_apple", "hearthandharvest:golden_apple_crate",
                List.of("cratedelight:golden_apple_crate", "bountifulfares:golden_apple_block"));
        unify(inputTag, outputCanon, "c:storage_blocks/golden_carrot", "hearthandharvest:golden_carrot_crate",
                List.of("cratedelight:golden_carrot_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/blueberry", "fruitsdelight:blueberry_crate",
                List.of("hearthandharvest:blueberry_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/cherry", "hearthandharvest:cherry_crate",
                List.of("vinery:cherry_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/lemon", "fruitsdelight:lemon_crate",
                List.of("culturaldelights:lemon_crate", "bountifulfares:lemon_block"));
        unify(inputTag, outputCanon, "c:storage_blocks/orange", "fruitsdelight:orange_crate",
                List.of("bountifulfares:orange_block"));
        unify(inputTag, outputCanon, "c:storage_blocks/mango", "fruitsdelight:mango_crate",
                List.of("muffins_thaidelight:mango_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/red_grape", "hearthandharvest:red_grape_crate",
                List.of("vinery:red_grape_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/sweet_berry", "hearthandharvest:sweet_berry_crate",
                List.of("cratedelight:berry_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/glow_berry", "hearthandharvest:glow_berry_crate",
                List.of("cratedelight:glowberry_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/cocoa_beans", "hearthandharvest:cocoa_bean_bag",
                List.of("cratedelight:cocoabeans_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/sugar", "hearthandharvest:sugar_bag",
                List.of("cratedelight:sugar_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/gunpowder", "hearthandharvest:gunpowder_bag",
                List.of("cratedelight:gunpowder_bag"));
        unify(inputTag, outputCanon, "c:storage_blocks/brown_mushroom", "hearthandharvest:brown_mushroom_crate",
                List.of("cratedelight:brown_mushroom_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/red_mushroom", "hearthandharvest:red_mushroom_crate",
                List.of("cratedelight:red_mushroom_crate"));
        unify(inputTag, outputCanon, "c:storage_blocks/feather", "supplementaries:feather_block",
                List.of("hearthandharvest:feather_bag"));

        INPUT_TO_TAG = Collections.unmodifiableMap(inputTag);
        OUTPUT_TO_CANONICAL = Collections.unmodifiableMap(outputCanon);

        Map<ResourceLocation, ResourceLocation> dropCanon = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : outputCanon.entrySet()) {
            dropCanon.put(ResourceLocation.parse(entry.getKey()), ResourceLocation.parse(entry.getValue()));
        }
        DROP_TO_CANONICAL = Collections.unmodifiableMap(dropCanon);
    }

    // Keep outputs, secondary drops, conditions and tools intact. Only narrow the input
    // so sub-forms (cloves/chops/slices) can join cooking tags without causing cutting/crate loops.
    private static final Map<String, String> CUTTING_INPUTS = Map.ofEntries(
            Map.entry("moredelight:cutting/bread_slice", "unbound:whole_bread"),
            Map.entry("culturaldelights:cutting/raw_calamari", "unbound:whole_raw_squid"),
            Map.entry("culturaldelights:cutting/raw_calamari_from_glowsquid", "unbound:whole_glow_squid"),
            Map.entry("minersdelight:cutting/squid", "unbound:whole_miners_squid"),
            Map.entry("minersdelight:cutting/glow_squid", "unbound:whole_miners_glow_squid"),
            Map.entry("oceansdelight:cutting/cutting/tentacles", "c:foods/raw_squid_tentacles"),
            Map.entry("rusticdelight:cutting/calamari_slice", "unbound:whole_calamari"),
            Map.entry("rusticdelight:cutting/cooked_calamari_slice", "unbound:whole_cooked_calamari"),
            Map.entry("dumplings_delight:garlic_clove", "unbound:whole_garlic"),
            Map.entry("ubesdelight:farmersdelight/cutting/garlic_chop_from_garlic", "unbound:whole_garlic"),
            Map.entry("ubesdelight:create/mixing/chopped_garlic_from_mixing", "unbound:whole_garlic"),
            Map.entry("dumplings_delight:garlic_crate", "unbound:whole_garlic"),
            Map.entry("ubesdelight:minecraft/decorations/garlic_crate", "unbound:whole_garlic"),
            Map.entry("ubesdelight:farmersdelight/cutting/ginger_chop_from_ginger", "unbound:whole_ginger"),
            Map.entry("ubesdelight:create/mixing/chopped_ginger_from_mixing", "unbound:whole_ginger"),
            Map.entry("ubesdelight:minecraft/decorations/ginger_crate", "unbound:whole_ginger"));

    private static void adaptIngredients(ResourceLocation id, JsonObject recipe) {
        String tag = CUTTING_INPUTS.get(id.toString());
        if (tag != null) {
            if (recipe.get("ingredients") instanceof JsonArray ingredients
                    && ingredients.size() == 1 && ingredients.get(0) instanceof JsonObject input
                    && input.size() == 1 && (input.has("item") || input.has("tag"))) {
                input.remove("item");
                input.addProperty("tag", tag);
            } else if (recipe.get("key") instanceof JsonObject keyObj && keyObj.size() == 1) {
                for (Map.Entry<String, JsonElement> entry : keyObj.entrySet()) {
                    if (entry.getValue() instanceof JsonObject input
                            && input.size() == 1 && (input.has("item") || input.has("tag"))) {
                        input.remove("item");
                        input.addProperty("tag", tag);
                    }
                }
            }
        }
        if (recipe.get("ingredients") instanceof JsonArray ingredients
                && id.getNamespace().equals("createcafe") && id.getPath().startsWith("mixing/")) {
            for (JsonElement element : ingredients) {
                if (element instanceof JsonObject fluid && fluid.has("fluidTag")
                        && !fluid.has("fluid_tag") && !fluid.has("fluid")) {
                    fluid.add("tag", fluid.remove("fluidTag"));
                    fluid.addProperty("type", "neoforge:tag");
                }
            }
        }
    }

    private ItemUnification() {}

    private static void unify(Map<String, String> inputTag, Map<String, String> outputCanon,
                              String tag, String canonical, List<String> duplicates) {
        inputTag.put(canonical, tag);
        for (String dup : duplicates) {
            inputTag.put(dup, tag);
            outputCanon.put(dup, canonical);
        }
    }

    private static void tagOnly(Map<String, String> inputTag, String tag, List<String> items) {
        for (String item : items) {
            inputTag.put(item, tag);
        }
    }

    public static void unifyAll(Map<ResourceLocation, JsonElement> recipes) {
        int[] stats = new int[3]; // [inputsRewritten, outputsRewritten, recipesTouched]
        for (Map.Entry<ResourceLocation, JsonElement> entry : recipes.entrySet()) {
            ResourceLocation id = entry.getKey();
            if ("unbound_unify".equals(id.getNamespace())) {
                continue;
            }
            int beforeIn = stats[0];
            int beforeOut = stats[1];
            if (entry.getValue() instanceof JsonObject recipe) adaptIngredients(id, recipe);
            unifyRecipeJson(entry.getValue(), stats);
            if (stats[0] != beforeIn || stats[1] != beforeOut) {
                stats[2]++;
            }
        }
        LOGGER.info("[UnboundUnify] Unified {} recipe inputs and {} recipe outputs across {} recipes.",
                stats[0], stats[1], stats[2]);
    }

    public static void unifyRecipeJson(JsonElement element, int[] stats) {
        if (element == null || !element.isJsonObject()) {
            return;
        }
        JsonObject root = element.getAsJsonObject();
        for (Map.Entry<String, JsonElement> field : root.entrySet()) {
            String key = field.getKey();
            JsonElement val = field.getValue();
            if (INPUT_KEYS.contains(key)) {
                rewriteInputs(val, stats);
            } else if (OUTPUT_KEYS.contains(key)) {
                rewriteOutputs(val, stats);
            }
        }
    }

    private static void rewriteInputs(JsonElement node, int[] stats) {
        if (node == null || node.isJsonNull()) {
            return;
        }
        if (node.isJsonArray()) {
            JsonArray arr = node.getAsJsonArray();
            for (int i = 0; i < arr.size(); i++) {
                rewriteInputs(arr.get(i), stats);
            }
            return;
        }
        if (!node.isJsonObject()) {
            return;
        }
        JsonObject obj = node.getAsJsonObject();

        // Legacy 1.20.1 compound item wrapper: {"type": "neoforge:compound", "ingredients": [{"item": "ns:id"}]}
        // Must run BEFORE the sequenced_assembly step check (which also checks has("type") && has("ingredients")).
        // Rewriting the inner item to {"tag": ...} inside "ingredients" triggers NeoForge 1.21.1's
        // CompoundFluidIngredient codec in Create processing recipes; unwrap single-item wrappers directly.
        if (obj.has("type") && obj.get("type").isJsonPrimitive()
                && "neoforge:compound".equals(obj.get("type").getAsString())
                && obj.has("ingredients") && obj.get("ingredients").isJsonArray()) {
            JsonArray inner = obj.getAsJsonArray("ingredients");
            if (inner.size() == 1 && inner.get(0).isJsonObject()) {
                JsonObject only = inner.get(0).getAsJsonObject();
                if (only.has("item") && only.get("item").isJsonPrimitive()
                        && !only.has("tag") && !only.has("components") && !only.has("nbt") && !only.has("fluid")) {
                    String tag = INPUT_TO_TAG.get(only.get("item").getAsString());
                    if (tag != null) {
                        obj.remove("type");
                        obj.remove("ingredients");
                        obj.addProperty("tag", tag);
                        stats[0]++;
                        return;
                    }
                }
            }
        }

        // Handle sequenced_assembly step objects cleanly (they contain their own ingredients & results)
        if (obj.has("type") && (obj.has("ingredients") || obj.has("results"))) {
            if (obj.has("ingredients")) {
                rewriteInputs(obj.get("ingredients"), stats);
            }
            if (obj.has("results")) {
                rewriteOutputs(obj.get("results"), stats);
            }
            return;
        }

        // A component predicate is not equivalent to a tag, even for a known duplicate.
        if (obj.has("type") && obj.get("type").isJsonPrimitive()
                && "neoforge:components".equals(obj.get("type").getAsString())) {
            return;
        }

        // Standard single-item ingredient object: {"item": "ns:id"} (without tag/components/nbt/fluid)
        if (obj.has("item") && obj.get("item").isJsonPrimitive()
                && !obj.has("tag") && !obj.has("components") && !obj.has("nbt") && !obj.has("fluid")) {
            String itemId = obj.get("item").getAsString();
            String tag = INPUT_TO_TAG.get(itemId);
            if (tag != null) {
                obj.remove("item");
                obj.addProperty("tag", tag);
                stats[0]++;
                return;
            }
        }

        // Recurse into nested ingredient maps/wrappers (e.g., shaped recipe "key": {"A": {...}}, neoforge compound ingredients)
        for (Map.Entry<String, JsonElement> child : obj.entrySet()) {
            String ck = child.getKey();
            if ("components".equals(ck) || "nbt".equals(ck) || "fluid".equals(ck)
                    || "transitionalItem".equals(ck) || "tool".equals(ck)) {
                continue;
            }
            rewriteInputs(child.getValue(), stats);
        }
    }

    private static void rewriteOutputs(JsonElement node, int[] stats) {
        if (node == null || node.isJsonNull()) {
            return;
        }
        if (node.isJsonArray()) {
            JsonArray arr = node.getAsJsonArray();
            for (int i = 0; i < arr.size(); i++) {
                rewriteOutputs(arr.get(i), stats);
            }
            return;
        }
        if (!node.isJsonObject()) {
            return;
        }
        JsonObject obj = node.getAsJsonObject();

        // Standard 1.21.1 result object: {"id": "ns:id", "count": 1}
        if (obj.has("id") && obj.get("id").isJsonPrimitive() && !obj.has("components")) {
            String outId = obj.get("id").getAsString();
            String canonical = OUTPUT_TO_CANONICAL.get(outId);
            if (canonical != null) {
                obj.addProperty("id", canonical);
                stats[1]++;
            }
        }
        // Legacy / custom format: {"item": "ns:id"} OR Farmer's Delight cutting format {"item": {"id": "ns:id", "count": 2}}
        if (obj.has("item")) {
            JsonElement itemEl = obj.get("item");
            if (itemEl.isJsonPrimitive() && !obj.has("components")) {
                String outId = itemEl.getAsString();
                String canonical = OUTPUT_TO_CANONICAL.get(outId);
                if (canonical != null) {
                    obj.addProperty("item", canonical);
                    stats[1]++;
                }
            } else if (itemEl.isJsonObject()) {
                rewriteOutputs(itemEl, stats);
            }
        }
    }
}
