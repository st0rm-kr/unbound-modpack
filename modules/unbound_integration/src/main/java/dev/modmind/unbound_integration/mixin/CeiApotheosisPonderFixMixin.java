package dev.modmind.unbound_integration.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.objectweb.asm.Opcodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 修复 Create: Enchantment Industry 2.4.2 与 Apotheosis 8.9.0 的思索（Ponder）兼容性崩溃。
 * <p>
 * Apotheosis 8.9.0 将 {@code Apoth.Items.RARE_MATERIAL} 和 {@code MYTHIC_MATERIAL} 重命名为
 * {@code LUMINOUS_CRYSTAL_SHARD}（{@code apotheosis:luminous_crystal_shard}）和
 * {@code GODFORGED_PEARL}（{@code apotheosis:godforged_pearl}）。
 * 导致打开鼓风机（{@code create:encased_fan}）思索动画（含 Create: Dragons Plus 批量染色等所有场景）时，
 * 编译 {@code CEIAXPonderScenes.bulkSalvaging} 抛出 {@link NoSuchFieldError}，被 JEI 拦截为“获取原料提示框时崩溃”。
 */
@Pseudo
@Mixin(
    targets = "plus.dragons.createenchantmentindustry.integration.apotheosis.client.ponder.CEIAXPonderScenes",
    remap = false
)
public abstract class CeiApotheosisPonderFixMixin {
    @Unique
    private static final Logger UNBOUND$LOGGER = LoggerFactory.getLogger("UnboundFix");
    @Unique
    private static final AtomicBoolean UNBOUND$LOGGED = new AtomicBoolean(false);

    @Redirect(
        method = "bulkSalvaging",
        at = @At(
            value = "FIELD",
            target = "Ldev/shadowsoffire/apotheosis/Apoth$Items;RARE_MATERIAL:Lnet/minecraft/core/Holder;",
            opcode = Opcodes.GETSTATIC
        ),
        require = 0
    )
    private static Holder<Item> unbound$redirectRareMaterial() {
        return unbound$resolveHolder("apotheosis:luminous_crystal_shard", "apotheosis:rare_material");
    }

    @Redirect(
        method = "lambda$bulkSalvaging$4",
        at = @At(
            value = "FIELD",
            target = "Ldev/shadowsoffire/apotheosis/Apoth$Items;MYTHIC_MATERIAL:Lnet/minecraft/core/Holder;",
            opcode = Opcodes.GETSTATIC
        ),
        require = 0
    )
    private static Holder<Item> unbound$redirectMythicMaterial() {
        return unbound$resolveHolder("apotheosis:godforged_pearl", "apotheosis:mythic_material");
    }

    @Unique
    private static Holder<Item> unbound$resolveHolder(String primaryId, String legacyId) {
        if (UNBOUND$LOGGED.compareAndSet(false, true)) {
            UNBOUND$LOGGER.info("[UnboundFix] Redirected Create: Enchantment Industry Ponder Apoth.Items rarity material fields for Apotheosis 8.9.0 compatibility.");
        }
        return BuiltInRegistries.ITEM.getHolder(ResourceLocation.parse(primaryId))
            .or(() -> BuiltInRegistries.ITEM.getHolder(ResourceLocation.parse(legacyId)))
            .<Holder<Item>>map(h -> h)
            .orElseGet(() -> BuiltInRegistries.ITEM.wrapAsHolder(Items.AMETHYST_SHARD));
    }
}
