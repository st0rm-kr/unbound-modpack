package dev.modmind.unbound_integration.client.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 为 ExtendedAE 的 ME 装罐机（ME Canner）注册专属 JEI 配方分类（流体灌装 & 流体排空）：
 * <ul>
 *   <li>支持空玻璃瓶 + 250 mB 水 ⇄ 水瓶（配合 ExtendedAeCanerBottleMixin）</li>
 *   <li>自动收录全包所有合法流体桶（空铁桶 + 1000 mB 流体 ⇄ 流体桶）</li>
 *   <li>原生适配 AE2 ME 样板编码终端的「+」一键填样板功能</li>
 * </ul>
 */
@JeiPlugin
public final class MeCanerJeiPlugin implements IModPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("UnboundJEI");
    private static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath("unbound_integration", "me_caner_jei");
    private static final ResourceLocation CANER_ITEM_ID =
            ResourceLocation.fromNamespaceAndPath("extendedae", "caner");

    public static final RecipeType<CanerRecipe> FILL_TYPE =
            RecipeType.create("unbound_integration", "me_caner_fill", CanerRecipe.class);
    public static final RecipeType<CanerRecipe> EMPTY_TYPE =
            RecipeType.create("unbound_integration", "me_caner_empty", CanerRecipe.class);

    public record CanerRecipe(
            ItemStack emptyContainer,
            Fluid fluid,
            long fluidAmountMb,
            ItemStack filledContainer
    ) {}

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    private static Optional<Item> findCanerItem() {
        return BuiltInRegistries.ITEM.getOptional(CANER_ITEM_ID).filter(i -> i != Items.AIR);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        Optional<Item> caner = findCanerItem();
        if (caner.isEmpty()) return;
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new FillCategory(guiHelper, caner.get()),
                new EmptyCategory(guiHelper, caner.get())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (findCanerItem().isEmpty()) return;
        List<CanerRecipe> recipes = buildRecipes();
        registration.addRecipes(FILL_TYPE, recipes);
        registration.addRecipes(EMPTY_TYPE, recipes);
        LOGGER.info("[UnboundJEI] Registered {} ExtendedAE ME Canner fill/empty JEI recipes.", recipes.size());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        Optional<Item> caner = findCanerItem();
        if (caner.isEmpty()) return;
        ItemStack stack = new ItemStack(caner.get());
        registration.addRecipeCatalyst(stack, FILL_TYPE);
        registration.addRecipeCatalyst(stack, EMPTY_TYPE);
    }

    private static List<CanerRecipe> buildRecipes() {
        List<CanerRecipe> list = new ArrayList<>();
        // 1. 置顶：空玻璃瓶 + 250 mB 水 ⇄ 水瓶
        list.add(new CanerRecipe(
                new ItemStack(Items.GLASS_BOTTLE),
                Fluids.WATER,
                250L,
                PotionContents.createItemStack(Items.POTION, Potions.WATER)
        ));
        // 2. 置顶：最常用的原版水桶与熔岩桶
        list.add(new CanerRecipe(new ItemStack(Items.BUCKET), Fluids.WATER, 1000L, new ItemStack(Items.WATER_BUCKET)));
        list.add(new CanerRecipe(new ItemStack(Items.BUCKET), Fluids.LAVA, 1000L, new ItemStack(Items.LAVA_BUCKET)));

        Set<Item> seenBuckets = new HashSet<>();
        seenBuckets.add(Items.WATER_BUCKET);
        seenBuckets.add(Items.LAVA_BUCKET);
        seenBuckets.add(Items.BUCKET);
        seenBuckets.add(Items.AIR);

        // 3. 动态收录全包所有合法源流体的流体桶
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid == Fluids.EMPTY || fluid == Fluids.WATER || fluid == Fluids.LAVA) continue;
            if (!fluid.isSource(fluid.defaultFluidState())) continue;
            Item bucket = fluid.getBucket();
            if (bucket == null || !seenBuckets.add(bucket)) continue;
            ItemStack filledStack = new ItemStack(bucket);
            if (!(bucket instanceof BucketItem) && filledStack.getCapability(Capabilities.FluidHandler.ITEM) == null) {
                continue;
            }
            list.add(new CanerRecipe(new ItemStack(Items.BUCKET), fluid, 1000L, filledStack));
        }
        return list;
    }

    private abstract static class BaseCanerCategory implements IRecipeCategory<CanerRecipe> {
        protected static final int WIDTH = 146;
        protected static final int HEIGHT = 48;

        private final RecipeType<CanerRecipe> type;
        private final Component title;
        private final Component footer;
        private final IDrawable icon;

        protected BaseCanerCategory(IGuiHelper guiHelper, Item canerItem, RecipeType<CanerRecipe> type,
                                    String titleKey, String footerKey) {
            this.type = type;
            this.title = Component.translatable(titleKey);
            this.footer = Component.translatable(footerKey);
            this.icon = guiHelper.createDrawableItemLike(canerItem);
        }

        @Override
        public RecipeType<CanerRecipe> getRecipeType() {
            return this.type;
        }

        @Override
        public Component getTitle() {
            return this.title;
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void draw(CanerRecipe recipe, IRecipeSlotsView recipeSlotsView,
                         GuiGraphics guiGraphics, double mouseX, double mouseY) {
            Font font = Minecraft.getInstance().font;
            int textWidth = font.width(this.footer);
            guiGraphics.drawString(font, this.footer, (WIDTH - textWidth) / 2, 36, 0xFF555555, false);
        }
    }

    private static final class FillCategory extends BaseCanerCategory {
        FillCategory(IGuiHelper guiHelper, Item canerItem) {
            super(guiHelper, canerItem, FILL_TYPE,
                    "gui.unbound_integration.jei.caner_fill",
                    "gui.unbound_integration.jei.caner_fill.hint");
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, CanerRecipe recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 12, 8)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.emptyContainer().copy());
            builder.addSlot(RecipeIngredientRole.INPUT, 52, 8)
                    .setStandardSlotBackground()
                    .setFluidRenderer(Math.max(1000L, recipe.fluidAmountMb()), false, 16, 16)
                    .addFluidStack(recipe.fluid(), recipe.fluidAmountMb());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 112, 8)
                    .setOutputSlotBackground()
                    .addItemStack(recipe.filledContainer().copy());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, CanerRecipe recipe, IFocusGroup focuses) {
            builder.addRecipePlusSign(34, 10);
            builder.addAnimatedRecipeArrow(40).setPosition(76, 8);
        }
    }

    private static final class EmptyCategory extends BaseCanerCategory {
        EmptyCategory(IGuiHelper guiHelper, Item canerItem) {
            super(guiHelper, canerItem, EMPTY_TYPE,
                    "gui.unbound_integration.jei.caner_empty",
                    "gui.unbound_integration.jei.caner_empty.hint");
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, CanerRecipe recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 16, 8)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.filledContainer().copy());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 76, 8)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.emptyContainer().copy());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 116, 8)
                    .setStandardSlotBackground()
                    .setFluidRenderer(Math.max(1000L, recipe.fluidAmountMb()), false, 16, 16)
                    .addFluidStack(recipe.fluid(), recipe.fluidAmountMb());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, CanerRecipe recipe, IFocusGroup focuses) {
            builder.addAnimatedRecipeArrow(40).setPosition(42, 8);
            builder.addRecipePlusSign(98, 10);
        }
    }
}
