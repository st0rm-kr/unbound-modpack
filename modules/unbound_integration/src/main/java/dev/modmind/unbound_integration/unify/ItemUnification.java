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
 * Single source of truth for UNBOUND modpack item unification (raw ingredients,
 * crops, seafood, and industrial metals; finished dishes/drinks are intentionally
 * preserved for Spice of Life: Carrot Edition variety).
 */
public final class ItemUnification {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Set<String> INPUT_KEYS = Set.of(
            "ingredient", "ingredients", "key", "input", "inputs",
            "addition", "base", "template", "sequence"
    );

    private static final Set<String> OUTPUT_KEYS = Set.of(
            "result", "results", "output", "outputs"
    );

    public static final Map<String, String> INPUT_TO_TAG;
    public static final Map<String, String> OUTPUT_TO_CANONICAL;
    public static final Map<ResourceLocation, ResourceLocation> DROP_TO_CANONICAL;

    static {
        Map<String, String> inputTag = new LinkedHashMap<>();
        Map<String, String> outputCanon = new LinkedHashMap<>();

        // ===== 1. Baking & Core Cooking Ingredients =====
        // Wheat dough -> farmersdelight:wheat_dough
        unify(inputTag, outputCanon, "c:doughs/wheat", "farmersdelight:wheat_dough",
                List.of("create:dough", "refurbished_furniture:dough"));
        // Wheat flour -> create:wheat_flour
        unify(inputTag, outputCanon, "c:flours/wheat", "create:wheat_flour",
                List.of("hearthandharvest:flour", "refurbished_furniture:wheat_flour"));
        // Salt -> hearthandharvest:salt
        unify(inputTag, outputCanon, "c:salts", "hearthandharvest:salt",
                List.of("culturaldelights:salt", "hybrid_delights:salt", "refurbished_furniture:sea_salt"));
        unify(inputTag, outputCanon, "c:storage_blocks/salt", "hearthandharvest:salt_block",
                List.of("culturaldelights:salt_block"));
        // Butter -> hearthandharvest:butter
        unify(inputTag, outputCanon, "c:foods/butter", "hearthandharvest:butter",
                List.of("culturaldelights:butter", "create_biotech:butter"));
        // Cheese slice/wedge -> hearthandharvest:cheese_slice (+ brewinandchewin flaxen wedge input interop)
        unify(inputTag, outputCanon, "c:foods/cheese", "hearthandharvest:cheese_slice",
                List.of("culturaldelights:cheese_wedge", "refurbished_furniture:cheese"));
        tagOnly(inputTag, "c:foods/cheese", List.of("brewinandchewin:flaxen_cheese_wedge"));
        unify(inputTag, outputCanon, "c:foods/cheese_wheel", "hearthandharvest:cheese_wheel",
                List.of("culturaldelights:cheese_wheel"));
        // Cooking oil -> hearthandharvest:cooking_oil
        unify(inputTag, outputCanon, "c:foods/cooking_oil", "hearthandharvest:cooking_oil",
                List.of("culturaldelights:cooking_oil"));
        // Chocolate bar -> create:bar_of_chocolate
        unify(inputTag, outputCanon, "c:foods/chocolate", "create:bar_of_chocolate",
                List.of("hearthandharvest:chocolate_bar"));
        // Brine bottle & bucket -> hearthandharvest
        unify(inputTag, outputCanon, "c:foods/brine", "hearthandharvest:brine_bottle",
                List.of("hybrid_delights:brine_bottle"));
        unify(inputTag, outputCanon, "c:buckets/brine", "hearthandharvest:brine_bucket",
                List.of("hybrid_aquatic:brine_bucket"));
        // Pepper powder -> mynethersdelight:pepper_powder
        unify(inputTag, outputCanon, "c:foods/pepper_powder", "mynethersdelight:pepper_powder",
                List.of("barbequesdelight:pepper_powder"));
        // Bread slice -> mynethersdelight:slices_of_bread
        unify(inputTag, outputCanon, "c:foods/bread_slice", "mynethersdelight:slices_of_bread",
                List.of("refurbished_furniture:bread_slice"));

        // ===== 2. Crops & Seeds (Corn canonicalized to Cultural Delights per user preference) =====
        unify(inputTag, outputCanon, "c:crops/corn", "culturaldelights:corn_cob",
                List.of("hearthandharvest:corn"));
        unify(inputTag, outputCanon, "c:seeds/corn", "culturaldelights:corn_kernels",
                List.of("hearthandharvest:corn_kernels"));
        // Tortilla input interop (keep both finished foods for Spice of Life)
        tagOnly(inputTag, "c:foods/tortilla", List.of("culturaldelights:tortilla", "hearthandharvest:tortilla"));
        // Flax seeds & Rope: tag-only interop (distinct planting/block mechanics preserved)
        tagOnly(inputTag, "c:seeds/flax", List.of("supplementaries:flax_seeds", "silentgear:flax_seeds"));
        tagOnly(inputTag, "c:ropes", List.of("farmersdelight:rope", "supplementaries:rope"));

        // ===== 3. Seafood & Meat Ingredients =====
        unify(inputTag, outputCanon, "c:foods/raw_crab", "crabbersdelight:crab",
                List.of("hybrid_aquatic:raw_crab", "naturalist:crab", "naturalist:crab_meat"));
        unify(inputTag, outputCanon, "c:foods/cooked_crab", "crabbersdelight:cooked_crab",
                List.of("hybrid_aquatic:cooked_crab", "naturalist:cooked_crab_meat"));
        unify(inputTag, outputCanon, "c:foods/raw_shrimp", "crabbersdelight:shrimp",
                List.of("hybrid_aquatic:raw_shrimp"));
        unify(inputTag, outputCanon, "c:foods/cooked_shrimp", "crabbersdelight:cooked_shrimp",
                List.of("hybrid_aquatic:cooked_shrimp"));
        tagOnly(inputTag, "c:foods/clam", List.of("crabbersdelight:clam", "crittersandcompanions:clam"));
        unify(inputTag, outputCanon, "c:foods/raw_clam", "crabbersdelight:raw_clam_meat",
                List.of("naturalist:clam_meat"));
        unify(inputTag, outputCanon, "c:foods/cooked_clam", "crabbersdelight:cooked_clam_meat",
                List.of("naturalist:cooked_clam_meat", "hybrid_aquatic:cooked_clam"));
        unify(inputTag, outputCanon, "c:foods/raw_pufferfish_slice", "crabbersdelight:pufferfish_slice",
                List.of("hybrid_delights:pufferfish_slice"));
        unify(inputTag, outputCanon, "c:foods/cooked_pufferfish_slice", "crabbersdelight:cooked_pufferfish_slice",
                List.of("hybrid_delights:cooked_pufferfish_slice"));
        unify(inputTag, outputCanon, "c:foods/raw_squid", "crabbersdelight:raw_squid_tentacles",
                List.of("hybrid_aquatic:raw_tentacle"));
        tagOnly(inputTag, "c:foods/raw_squid", List.of("culturaldelights:squid"));
        unify(inputTag, outputCanon, "c:foods/cooked_squid", "crabbersdelight:cooked_squid_tentacles",
                List.of("hybrid_aquatic:cooked_tentacle"));
        tagOnly(inputTag, "c:foods/cooked_squid", List.of("culturaldelights:cooked_squid"));
        tagOnly(inputTag, "c:foods/calamari", List.of("culturaldelights:raw_calamari", "oceansdelight:squid_rings"));
        tagOnly(inputTag, "c:foods/cooked_lobster", List.of("hybrid_aquatic:cooked_lobster", "crabbersdelight:cooked_clawster"));
        unify(inputTag, outputCanon, "c:foods/raw_sausage", "hearthandharvest:raw_sausage",
                List.of("culturaldelights:raw_sausage"));
        unify(inputTag, outputCanon, "c:foods/cooked_sausage", "hearthandharvest:cooked_sausage",
                List.of("culturaldelights:cooked_sausage"));
        unify(inputTag, outputCanon, "c:foods/jerky", "hearthandharvest:jerky",
                List.of("brewinandchewin:jerky"));
        unify(inputTag, outputCanon, "c:gems/pearl", "hybrid_aquatic:pearl",
                List.of("crabbersdelight:pearl", "crittersandcompanions:pearl"));
        unify(inputTag, outputCanon, "c:storage_blocks/pearl", "hybrid_aquatic:pearl_block",
                List.of("crabbersdelight:pearl_block"));
        tagOnly(inputTag, "c:foods/anglerfish", List.of("hybrid_aquatic:anglerfish", "naturalist:anglerfish"));
        tagOnly(inputTag, "c:foods/piranha", List.of("hybrid_aquatic:piranha", "naturalist:piranha"));
        tagOnly(inputTag, "c:foods/blobfish", List.of("hybrid_aquatic:blobfish", "naturalist:blobfish"));

        // ===== 4. Industrial Metals, Plates & Rods =====
        unify(inputTag, outputCanon, "c:plates/zinc", "createaddition:zinc_sheet",
                List.of("create_biotech:zinc_sheet", "createcasing:zinc_sheet"));
        unify(inputTag, outputCanon, "c:plates/copper", "create:copper_sheet",
                List.of("superbwarfare:copper_plate"));
        unify(inputTag, outputCanon, "c:ingots/steel", "superbwarfare:steel_ingot",
                List.of("createbigcannons:steel_ingot"));
        unify(inputTag, outputCanon, "c:storage_blocks/steel", "superbwarfare:steel_block",
                List.of("createbigcannons:steel_block"));
        unify(inputTag, outputCanon, "c:ingots/bronze", "createbigcannons:bronze_ingot",
                List.of("silentgear:bronze_ingot"));
        // Iron rod: tag-only interop so Silent Gear material rod crafting stays intact
        tagOnly(inputTag, "c:rods/iron", List.of("createaddition:iron_rod", "silentgear:iron_rod"));

        INPUT_TO_TAG = Collections.unmodifiableMap(inputTag);
        OUTPUT_TO_CANONICAL = Collections.unmodifiableMap(outputCanon);

        Map<ResourceLocation, ResourceLocation> dropCanon = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : outputCanon.entrySet()) {
            dropCanon.put(ResourceLocation.parse(entry.getKey()), ResourceLocation.parse(entry.getValue()));
        }
        DROP_TO_CANONICAL = Collections.unmodifiableMap(dropCanon);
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
