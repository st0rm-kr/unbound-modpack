package dev.modmind.unbound_integration.motor;

import com.simibubi.create.api.stress.BlockStressValues;
import dev.modmind.unbound_integration.ModMindEntry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers the Singularity Electric Motor block, item, block entity, FE capability, and Create stress value.
 */
public final class SingularityMotorRegistry {
    public static final String ID = "singularity_electric_motor";
    public static final String FULL_ID = ModMindEntry.MOD_ID + ":" + ID;

    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, ModMindEntry.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, ModMindEntry.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModMindEntry.MOD_ID);

    public static final DeferredHolder<Block, SingularityElectricMotorBlock> SINGULARITY_ELECTRIC_MOTOR_BLOCK =
            BLOCKS.register(ID, () -> new SingularityElectricMotorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(5.0f, 1200.0f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(SingularityElectricMotorBlock.ACTIVE) ? 9 : 2)
            ));

    public static final DeferredHolder<Item, BlockItem> SINGULARITY_ELECTRIC_MOTOR_ITEM =
            ITEMS.register(ID, () -> new SingularityMotorBlockItem(
                    SINGULARITY_ELECTRIC_MOTOR_BLOCK.get(),
                    new Item.Properties().rarity(Rarity.EPIC)
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SingularityElectricMotorBlockEntity>>
            SINGULARITY_ELECTRIC_MOTOR_BE =
            BLOCK_ENTITIES.register(ID, () -> BlockEntityType.Builder.of(
                    (pos, state) -> new SingularityElectricMotorBlockEntity(
                            SingularityMotorRegistry.SINGULARITY_ELECTRIC_MOTOR_BE.get(), pos, state),
                    SINGULARITY_ELECTRIC_MOTOR_BLOCK.get()
            ).build(null));

    private SingularityMotorRegistry() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(SingularityMotorRegistry::registerCapabilities);
        modBus.addListener(SingularityMotorRegistry::onCommonSetup);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                SINGULARITY_ELECTRIC_MOTOR_BE.get(),
                SingularityElectricMotorBlockEntity::getEnergyStorage
        );
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> BlockStressValues.CAPACITIES.register(
                SINGULARITY_ELECTRIC_MOTOR_BLOCK.get(),
                () -> 1_000_000.0
        ));
    }

    private static final class SingularityMotorBlockItem extends BlockItem {
        SingularityMotorBlockItem(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("tooltip.unbound_integration.singularity_electric_motor.line1")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.unbound_integration.singularity_electric_motor.line2")
                    .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.unbound_integration.singularity_electric_motor.line3")
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.unbound_integration.singularity_electric_motor.line4")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
