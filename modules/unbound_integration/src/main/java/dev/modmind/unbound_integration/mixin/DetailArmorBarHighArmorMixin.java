package dev.modmind.unbound_integration.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.redlimerl.detailab.DetailArmorBar;
import com.redlimerl.detailab.config.DetailArmorBarConfig;
import com.redlimerl.detailab.render.ArmorBarRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces Detail Armor Bar Reconstructed's confusing >20 armor paging behavior
 * (which resets the bar to dark empty slots and renders floating unnumbered icons off to the left)
 * with a clean Colorful-Hearts-style layered tier armor bar plus a crisp total armor readout.
 * For armor <= 20, Detail Armor Bar renders untouched with all material, trim, and enchant visuals.
 */
@Pseudo
@Mixin(value = ArmorBarRenderer.class, remap = false)
public abstract class DetailArmorBarHighArmorMixin {

    @Unique
    private static final ResourceLocation UNBOUND_ARMOR_FULL =
            ResourceLocation.withDefaultNamespace("hud/armor_full");

    // Layered armor tiers (20 armor per tier), visually harmonized with Colorful Hearts:
    // Tier 0 (1..20): Silver-White, Tier 1 (21..40): Gold, Tier 2 (41..60): Diamond Cyan,
    // Tier 3 (61..80): Emerald Green, Tier 4 (81..100): Amethyst Violet,
    // Tier 5 (101..120): Crimson Rose, Tier 6+ (121+): Solar Mythic Orange (cycles cleanly)
    @Unique
    private static final int[] UNBOUND_TIER_COLORS = new int[] {
            0xE8EEF2, // Tier 0: Iron / Silver
            0xFFD447, // Tier 1: Gold (21..40)
            0x4CE8FF, // Tier 2: Diamond Cyan (41..60)
            0x4BE878, // Tier 3: Emerald (61..80)
            0xC86DFF, // Tier 4: Amethyst (81..100)
            0xFF4D6D, // Tier 5: Crimson (101..120)
            0xFF9E2C  // Tier 6: Solar Orange (121..140+)
    };

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void unbound$renderLayeredHighArmor(GuiGraphics guiGraphics, Player player, int yPos, CallbackInfo ci) {
        if (player == null) {
            return;
        }
        int totalArmor = player.getArmorValue();
        if (totalArmor <= 20) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        DetailArmorBarConfig.Options options = DetailArmorBar.getConfig().getOptions();
        int baseX = mc.getWindow().getGuiScaledWidth() / 2 - 91 + options.armorBarOffsetX;
        int baseY = yPos + options.armorBarOffsetY;

        int tier = (totalArmor - 1) / 20; // >= 1 because totalArmor > 20
        int remainder = ((totalArmor - 1) % 20) + 1; // 1..20 points on current top tier

        int baseColor = unbound$tierColor(tier - 1);
        int topColor = unbound$tierColor(tier);
        boolean inverse = options.toggleInverseSlot;

        RenderSystem.enableBlend();
        try {
            // 1. Solid full previous-tier background across all 10 icons (never looks half-empty!)
            unbound$setTint(baseColor);
            for (int i = 0; i < 10; i++) {
                int x = inverse ? (baseX + (9 - i) * 8) : (baseX + i * 8);
                guiGraphics.blitSprite(UNBOUND_ARMOR_FULL, x, baseY, 9, 9);
            }

            // 2. Current-tier overlay filling left-to-right (or right-to-left if inverse)
            unbound$setTint(topColor);
            for (int i = 0; i < 10; i++) {
                int fullThreshold = (i + 1) * 2;
                int halfThreshold = i * 2 + 1;
                if (remainder < halfThreshold) {
                    break;
                }
                int x = inverse ? (baseX + (9 - i) * 8) : (baseX + i * 8);
                if (remainder >= fullThreshold) {
                    guiGraphics.blitSprite(UNBOUND_ARMOR_FULL, x, baseY, 9, 9);
                } else {
                    // Clip cleanly to half (5px) so the other half shows the solid previous tier underneath
                    if (inverse) {
                        guiGraphics.enableScissor(x + 4, baseY, x + 9, baseY + 9);
                    } else {
                        guiGraphics.enableScissor(x, baseY, x + 5, baseY + 9);
                    }
                    guiGraphics.blitSprite(UNBOUND_ARMOR_FULL, x, baseY, 9, 9);
                    guiGraphics.disableScissor();
                }
            }
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        // 3. Crisp total armor readout cleanly aligned to the left of the armor bar
        Font font = mc.font;
        String label = Integer.toString(totalArmor);
        int textX = baseX - 3 - font.width(label);
        guiGraphics.drawString(font, label, textX, baseY + 1, topColor, true);

        ci.cancel();
    }

    @Unique
    private static int unbound$tierColor(int tier) {
        if (tier <= 0) {
            return UNBOUND_TIER_COLORS[0];
        }
        int cycleLen = UNBOUND_TIER_COLORS.length - 1;
        return UNBOUND_TIER_COLORS[1 + ((tier - 1) % cycleLen)];
    }

    @Unique
    private static void unbound$setTint(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        RenderSystem.setShaderColor(r, g, b, 1.0f);
    }
}
