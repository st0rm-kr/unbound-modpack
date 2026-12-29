package dev.modmind.unbound_integration.enchant;

import com.mojang.logging.LogUtils;
import dev.modmind.unbound_integration.ModMindEntry;
import dev.modmind.unbound_integration.mixin.EnchantmentMenuAccessor;
import dev.modmind.unbound_integration.mixin.PlayerEnchantSeedAccessor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

import java.util.Arrays;

/**
 * Free one-click enchanting table reroll packet supporting Vanilla, Apothic Enchanting,
 * and Raven Enchanting tables (all inherit from {@link EnchantmentMenu}).
 */
public final class EnchantRerollNetwork {
    private static final Logger LOGGER = LogUtils.getLogger();

    private EnchantRerollNetwork() {}

    public enum RerollPayload implements CustomPacketPayload {
        INSTANCE;

        public static final Type<RerollPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "enchant_reroll"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RerollPayload> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<RerollPayload> type() {
            return TYPE;
        }
    }

    public static void registerOn(PayloadRegistrar registrar) {
        registrar.playToServer(RerollPayload.TYPE, RerollPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) {
                handleReroll(player);
            }
        });
    }

    private static void handleReroll(ServerPlayer player) {
        if (!(player.containerMenu instanceof EnchantmentMenu menu)) {
            return;
        }
        EnchantmentMenuAccessor menuAccess = (EnchantmentMenuAccessor) menu;
        Container enchantSlots = menuAccess.unbound$getEnchantSlots();

        int currentSeed = player.getEnchantmentSeed();
        int nextSeed = player.getRandom().nextInt();
        if (nextSeed == currentSeed) {
            nextSeed ^= 0x9E3779B9;
        }

        ((PlayerEnchantSeedAccessor) player).unbound$setEnchantmentSeed(nextSeed);
        menuAccess.unbound$getEnchantmentSeed().set(nextSeed);
        enchantSlots.setChanged();
        menu.slotsChanged(enchantSlots);
        menu.broadcastChanges();

        LOGGER.info("[EnchantReroll] {} rerolled seed {} -> {} costs={}",
                player.getScoreboardName(), currentSeed, nextSeed, Arrays.toString(menu.costs));

        player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.BOOK_PAGE_TURN,
                SoundSource.BLOCKS,
                0.85F,
                0.95F + player.getRandom().nextFloat() * 0.15F
        );
    }
}
