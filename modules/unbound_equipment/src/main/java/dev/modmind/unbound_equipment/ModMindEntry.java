package dev.modmind.unbound_equipment;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.*;
import java.util.function.Supplier;

@Mod(ModMindEntry.ID)
public final class ModMindEntry {
    public static final String ID = "unbound_equipment";
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID,path); }
    public static Item item(String path) { return BuiltInRegistries.ITEM.get(id(path)); }
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister<DataComponentType<?>> DATA = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,ID);
    static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL,ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU,ID);
    public static final Supplier<DataComponentType<Integer>> ENERGY = DATA.register("energy", () ->
        DataComponentType.<Integer>builder().persistent(Codec.intRange(0,Power.SUIT)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<ItemContainerContents>> BAY = DATA.register("module_bay", () ->
        DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build());
    public static final net.neoforged.neoforge.registries.DeferredHolder<ArmorMaterial,ArmorMaterial> ARMOR =
        MATERIALS.register("unbound", () -> new ArmorMaterial(Map.of(ArmorItem.Type.HELMET,5, ArmorItem.Type.CHESTPLATE,12,
            ArmorItem.Type.LEGGINGS,9, ArmorItem.Type.BOOTS,5),25,SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(item("unbound_alloy")),List.of(new ArmorMaterial.Layer(id("unbound"))),5f,0.15f));
    public static final Supplier<Item> SCANNER = ITEMS.register("stellar_scanner", ScannerItem::new);
    public static final Supplier<Station> STATION = BLOCKS.register("exo_refit_station", () ->
        new Station(BlockBehaviour.Properties.of().strength(5,10).noOcclusion().lightLevel(s -> 7)));
    public static final Supplier<BlockEntityType<Station.Entity>> ENTITY = ENTITIES.register("exo_refit_station",
        () -> BlockEntityType.Builder.of(Station.Entity::new,STATION.get()).build(null));
    public static final Supplier<MenuType<StationMenu>> MENU = MENUS.register("exo_refit_station",
        () -> new MenuType<>(StationMenu::new,FeatureFlags.DEFAULT_FLAGS));

    public ModMindEntry(IEventBus bus) {
        ITEMS.register("unbound_helmet", () -> new PowerArmor(ArmorItem.Type.HELMET));
        ITEMS.register("unbound_chestplate", () -> new PowerArmor(ArmorItem.Type.CHESTPLATE));
        ITEMS.register("unbound_leggings", () -> new PowerArmor(ArmorItem.Type.LEGGINGS));
        ITEMS.register("unbound_boots", () -> new PowerArmor(ArmorItem.Type.BOOTS));
        ITEMS.registerSimpleBlockItem("exo_refit_station",STATION);
        DATA.register(bus);
        MATERIALS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(ModMindEntry::caps);
        bus.addListener(ModMindEntry::tab);
        bus.addListener(Network::register);
    }
    private static void caps(RegisterCapabilitiesEvent e) {
        e.registerItem(Capabilities.EnergyStorage.ITEM,(s,c)->Power.of(s),SCANNER.get(),item("unbound_chestplate"),item(Regulator.ID));
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,ENTITY.get(),(be,side)->be.cell);
    }
    private static void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES)
            BuiltInRegistries.ITEM.entrySet().stream().filter(v->v.getKey().location().getNamespace().equals(ID))
                .forEach(v->e.accept(v.getValue()));
    }
}
