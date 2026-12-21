package dev.modmind.pocketbosses;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;
import dev.modmind.pocketbosses.api.PetSnapshotComponent;

@Mod(ModMindEntry.MOD_ID)
public final class ModMindEntry {
    public static final String MOD_ID = "pocketbosses";
    public static ResourceLocation id(String key) { return ResourceLocation.fromNamespaceAndPath(MOD_ID,key); }
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE,MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> DATA = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES,MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,MOD_ID);

    public static final Supplier<DataComponentType<PetSnapshotComponent>> SNAPSHOT = DATA.register("pet_snapshot",
        () -> DataComponentType.<PetSnapshotComponent>builder().persistent(PetSnapshotComponent.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(PetSnapshotComponent.CODEC)).build());
    public static final Supplier<AttachmentType<PlayerCodexData>> CODEX = ATTACHMENTS.register("codex",
        () -> AttachmentType.builder(PlayerCodexData::new).serialize(PlayerCodexData.CODEC).copyOnDeath().build());
    public static final Supplier<EntityType<PocketBossEntity>> PET = ENTITIES.register("pocket_boss",
        () -> EntityType.Builder.of(PocketBossEntity::new,MobCategory.CREATURE).sized(.67f,.86f)
            .clientTrackingRange(10).build(id("pocket_boss").toString()));
    public static final DeferredBlock<RevivalAltarBlock> ALTAR = BLOCKS.register("revival_altar",
        () -> new RevivalAltarBlock(BlockBehaviour.Properties.of().strength(3,12).noOcclusion().lightLevel(s -> 8)));
    public static final Supplier<BlockEntityType<RevivalAltarBlockEntity>> ALTAR_ENTITY = TILES.register("revival_altar",
        () -> BlockEntityType.Builder.of(RevivalAltarBlockEntity::new,ALTAR.get()).build(null));
    public static final DeferredItem<BlockItem> ALTAR_ITEM = ITEMS.registerSimpleBlockItem(ALTAR);
    public static final DeferredItem<BossPetEggItem> EGG = ITEMS.register("boss_pet_egg",
        () -> new BossPetEggItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DormantBossCoreItem> CORE = ITEMS.register("dormant_boss_core",
        () -> new DormantBossCoreItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static Item book() { return BuiltInRegistries.ITEM.get(id("boss_codex")); }

    public ModMindEntry(IEventBus bus,ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON,Config.COMMON);
        container.registerConfig(ModConfig.Type.CLIENT,Config.CLIENT);
        TABS.register("companions",() -> CreativeModeTab.builder().title(Component.translatable("tab.pocketbosses"))
            .icon(() -> new ItemStack(book())).displayItems((params,out) -> {
                out.accept(book());
                out.accept(ALTAR_ITEM.get());
                BossRegistry.select(BossRegistry.BUILTINS,mod -> net.neoforged.fml.ModList.get().isLoaded(mod),
                    BuiltInRegistries.ENTITY_TYPE::containsKey).values().forEach(d -> out.accept(BossPetEggItem.make(d,null,false)));
            }).build());
        for (DeferredRegister<?> register: new DeferredRegister<?>[]{DATA,ATTACHMENTS,BLOCKS,ITEMS,TILES,ENTITIES,TABS}) register.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(PET.get(),PocketBossEntity.attributes().build()));
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(PetFoods.INSTANCE::defaults));
        bus.addListener(Network::register);
    }
}
