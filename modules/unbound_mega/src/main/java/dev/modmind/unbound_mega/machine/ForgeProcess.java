package dev.modmind.unbound_mega.machine;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** Inputs stay locked in the machine until the last paid tick. No hidden work-in-progress items. */
public final class ForgeProcess {
    public static final int OUTPUT = 26;
    private static final int RATE = 2000;

    public record Ingredient(ResourceLocation id, int count) {}
    public record Recipe(ResourceLocation result, int cost, List<Ingredient> ingredients) {
        public boolean available(Predicate<ResourceLocation> exists) {
            return exists.test(result) && ingredients.stream().allMatch(i -> exists.test(i.id()));
        }
    }

    private static Ingredient raw(String name, int count) {
        return new Ingredient(ResourceLocation.parse("unbound:" + name), count);
    }
    private static Ingredient vanilla(String name, int count) {
        return new Ingredient(ResourceLocation.parse("minecraft:" + name), count);
    }
    private static Ingredient forged(String name) {
        return forged(name, 1);
    }
    private static Ingredient forged(String name, int count) {
        return new Ingredient(ResourceLocation.parse("unbound_equipment:" + name), count);
    }
    private static Recipe recipe(String name, int cost, Ingredient... ingredients) {
        return new Recipe(forged(name).id(), cost, List.of(ingredients));
    }

    public static final List<Recipe> RECIPES = List.of(
            recipe("stellar_alloy", 120000, raw("titanium_ingot", 2), raw("iridium_ingot", 1)),
            recipe("coronal_crystal", 160000, raw("peridot", 2), raw("red_phosphorus", 2)),
            recipe("stellar_core_matter", 320000, forged("stellar_alloy"), raw("perchlorate_salt", 2), raw("ammonia_crystal", 2)),
            recipe("singularity_crystal", 480000, forged("coronal_crystal"), raw("quicksilver", 2), raw("iridium_ingot", 2)),
            recipe("unbound_alloy", 960000, forged("stellar_alloy"), forged("stellar_core_matter"), forged("singularity_crystal")),
            recipe("unbound_helmet", 1200000, forged("unbound_alloy", 3), forged("coronal_crystal", 2), vanilla("tinted_glass", 1)),
            recipe("unbound_chestplate", 1800000, forged("unbound_alloy", 6), forged("stellar_core_matter", 1), forged("singularity_crystal", 1)),
            recipe("unbound_leggings", 1500000, forged("unbound_alloy", 6), forged("singularity_crystal", 1)),
            recipe("unbound_boots", 1200000, forged("unbound_alloy", 4), forged("coronal_crystal", 1)));

    static boolean registered(ResourceLocation id) { return BuiltInRegistries.ITEM.getOptional(id).isPresent(); }
    public static int availableRecipes() {
        return (int) RECIPES.stream().filter(r -> r.available(ForgeProcess::registered)).count();
    }

    public interface Port {
        boolean exists(ResourceLocation id);
        int matching(int slot, ResourceLocation id);
        void consume(int slot, int count);
        void produce(ResourceLocation result);

        default int count(ResourceLocation id) {
            int total = 0;
            for (int i = 0; i < OUTPUT; i++) total += matching(i, id);
            return total;
        }
        boolean fits(ResourceLocation result);
        boolean pay(int fe);
        default void finish(Recipe recipe) {
            for (var ingredient : recipe.ingredients()) {
                int left = ingredient.count();
                for (int i = 0; i < OUTPUT && left > 0; i++) {
                    int take = Math.min(left, matching(i, ingredient.id()));
                    if (take > 0) consume(i, take);
                    left -= take;
                }
            }
            produce(recipe.result());
        }
    }

    public static boolean input(int slot) { return slot >= 0 && slot < OUTPUT; }
    public static boolean output(int slot) { return slot == OUTPUT; }
    private Recipe current;
    private int paid;
    int progress() { return current == null ? 0 : (int)(1000L * paid / current.cost()); }

    private static boolean ready(Recipe r, Port port) {
        for (var i : r.ingredients()) if (port.count(i.id()) < i.count()) return false;
        return r.available(port::exists) && port.fits(r.result());
    }

    public boolean tick(int stage, Port port) {
        if (stage < 1) return false;
        if (current == null) {
            for (var recipe : RECIPES) {
                if (ready(recipe, port)) {
                    current = recipe;
                    break;
                }
            }
            if (current == null) return false;
        } else if (!ready(current, port)) return false;
        int charge = Math.min(current.cost() - paid, RATE << Math.min(2, stage - 1));
        if (!port.pay(charge)) return false;
        paid += charge;
        if (paid == current.cost()) {
            port.finish(current);
            current = null;
            paid = 0;
        }
        return true;
    }

    public void save(CompoundTag tag) {
        if (current != null) {
            tag.putString("forgeRecipe", current.result().toString());
            tag.putInt("forgePaid", paid);
        }
    }

    public void load(CompoundTag tag) {
        current = RECIPES.stream().filter(r -> r.result().toString().equals(tag.getString("forgeRecipe"))).findFirst().orElse(null);
        paid = current == null ? 0 : Math.clamp(tag.getInt("forgePaid"), 0, current.cost() - 1);
    }
}

