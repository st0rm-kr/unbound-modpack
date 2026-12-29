package dev.modmind.unbound_integration.client;

import com.mojang.logging.LogUtils;
import dev.modmind.unbound_integration.ModMindEntry;
import dev.modmind.unbound_integration.enchant.EnchantRerollNetwork;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/**
 * Adds a free one-click reroll tab button to Vanilla, Apothic, and Raven enchanting table screens.
 * Placed cleanly to the left of Apothic Enchanting's top-right info tab (x = leftPos + 145..172, y = topPos - 15).
 */
@EventBusSubscriber(modid = ModMindEntry.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class EnchantRerollClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int BUTTON_WIDTH = 46;
    private static final int BUTTON_HEIGHT = 16;

    private EnchantRerollClient() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof EnchantmentScreen screen)) {
            return;
        }
        int x = screen.getGuiLeft() + 96;
        int y = Math.max(2, screen.getGuiTop() - 17);
        Button rerollButton = Button.builder(
                        Component.translatable("unbound_integration.enchant.reroll"),
                        btn -> {
                            btn.setFocused(false);
                            screen.setFocused(null);
                            LOGGER.info("[EnchantReroll] Sending reroll request from {}", screen.getClass().getSimpleName());
                            PacketDistributor.sendToServer(EnchantRerollNetwork.RerollPayload.INSTANCE);
                        }
                )
                .bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("unbound_integration.enchant.reroll.tooltip")))
                .build();
        event.addListener(rerollButton);
    }
}
