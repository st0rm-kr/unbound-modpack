package dev.modmind.unbound_mega.compat.jei;

import dev.modmind.unbound_mega.ModMindEntry;
import dev.modmind.unbound_mega.machine.ForgeProcess;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class StellarForgeJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "jei_plugin");
    private static final RecipeType<ForgeProcess.Recipe> TYPE = RecipeType.create(
            ModMindEntry.MOD_ID, "stellar_forge", ForgeProcess.Recipe.class);

    @Override public ResourceLocation getPluginUid() { return UID; }

    private static ItemStack forgeCatalyst() {
        return new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "stellar_forge_core")));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<ForgeProcess.Recipe> available = ForgeProcess.RECIPES.stream()
                .filter(r -> r.available(id -> BuiltInRegistries.ITEM.getOptional(id).isPresent()))
                .toList();
        registration.addRecipes(TYPE, available);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        var catalyst = forgeCatalyst();
        if (!catalyst.isEmpty()) registration.addRecipeCatalyst(catalyst, TYPE);
    }

    private static final class Category implements IRecipeCategory<ForgeProcess.Recipe> {
        private final IDrawable icon;

        Category(IGuiHelper helper) {
            this.icon = helper.createDrawableItemStack(forgeCatalyst());
        }

        @Override public RecipeType<ForgeProcess.Recipe> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("block.unbound_mega.stellar_forge_core"); }
        @Override public int getWidth() { return 156; }
        @Override public int getHeight() { return 54; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ForgeProcess.Recipe recipe, IFocusGroup focuses) {
            var inputs = recipe.ingredients();
            for (int i = 0; i < inputs.size(); i++) {
                var ing = inputs.get(i);
                var item = BuiltInRegistries.ITEM.get(ing.id());
                builder.addSlot(RecipeIngredientRole.INPUT, 10 + i * 22, 18)
                        .addItemStack(new ItemStack(item, ing.count()));
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, 126, 18)
                    .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(recipe.result()), 1));
        }

        @Override
        public void draw(ForgeProcess.Recipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            g.fill(0, 0, getWidth(), getHeight(), 0xEE0B111C);
            g.renderOutline(0, 0, getWidth(), getHeight(), 0xFF39A8C4);
            g.fill(0, 0, getWidth(), 2, 0xFFF0C64A);
            for (int i = 0; i < recipe.ingredients().size(); i++) {
                int sx = 9 + i * 22;
                g.fill(sx, 17, sx + 18, 35, 0xFF142133);
                g.renderOutline(sx, 17, 18, 18, 0xFF326E87);
            }
            g.fill(125, 17, 143, 35, 0xFF1F1B10);
            g.renderOutline(125, 17, 18, 18, 0xFFF0C64A);
            var font = Minecraft.getInstance().font;
            g.drawString(font, ">>>", 92, 22, 0xFFF0C64A, false);
            String cost = String.format("%,d FE", recipe.cost());
            g.drawString(font, cost, 10, 41, 0xFF4CE0F5, false);
        }
    }
}
