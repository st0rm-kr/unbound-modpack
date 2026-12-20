package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega.ModMindEntry;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Machines {
    public enum Role {
        MASS_LAUNCHER, SPACE_ELEVATOR_BASE, SPACE_ELEVATOR_TERMINAL, ORBITAL_HARVESTER_CORE,
        ORBITAL_DROP_SENDER, ORBITAL_DROP_RECEIVER, STELLAR_RAY_RECEIVER, STELLAR_FORGE_CORE, COMMAND_HOLOTABLE, PLANETARY_LOGISTICS_PAD, MANTLE_DRILL_ANCHOR, RIFT_TAP_ANCHOR;

        public boolean elevator() { return this == SPACE_ELEVATOR_BASE || this == SPACE_ELEVATOR_TERMINAL; }
    }

    private static final String ID = ModMindEntry.MOD_ID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    public static final Supplier<MenuType<MachineMenu>> MACHINE = MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));
    public static final Supplier<MenuType<TargetMenu>> SELECT = MENUS.register("target", () -> IMenuTypeExtension.create(TargetMenu::new));
    static final Supplier<MultiblockProxyBlock> PROXY = BLOCKS.register("multiblock_proxy", MultiblockProxyBlock::new);
    static final Supplier<BlockEntityType<MultiblockProxyEntity>> PROXY_TYPE = ENTITIES.register("multiblock_proxy",
            () -> BlockEntityType.Builder.of(MultiblockProxyEntity::new, PROXY.get()).build(null));
    public static final Supplier<BlockEntityType<MachineEntity>> TYPE = ENTITIES.register("machine", () ->
            BlockEntityType.Builder.of(MachineEntity::new, BLOCKS.getEntries().stream().map(Supplier::get)
                    .filter(MachineBlock.class::isInstance).toArray(MachineBlock[]::new)).build(null));

    private Machines() {}

    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> VEHICLES = DeferredRegister.create(Registries.ENTITY_TYPE,ID);
    public static final Supplier<net.minecraft.world.entity.EntityType<ElevatorCabinEntity>> CABIN = VEHICLES.register("elevator_cabin", () ->
            net.minecraft.world.entity.EntityType.Builder.<ElevatorCabinEntity>of(ElevatorCabinEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(2.2f,2.5f).noSave().noSummon().fireImmune().clientTrackingRange(16).updateInterval(2).build(ID+":elevator_cabin"));

    public static void register(IEventBus bus) {
        VEHICLES.register(bus);
        for (var role : Role.values()) {
            String name = role.name().toLowerCase(Locale.ROOT);
            var block = BLOCKS.register(name, () -> new MachineBlock(role));
            ITEMS.registerSimpleBlockItem(name, block);
        }
        LiftSafety.install();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(Machines::capabilities);
        bus.addListener((net.neoforged.neoforge.event.ModifyDefaultComponentsEvent event) -> {
            var food = new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationModifier(.4f).build();
            for (String id : FOODS) event.modify(ingredient(id), builder ->
                    builder.set(net.minecraft.core.component.DataComponents.FOOD, food));
        });
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS)
                for (String id : FOODS) event.accept(ingredient(id));
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        });
    }

    private static final String[] FOODS = {"zero_g_starfruit","corona_pepper","mantle_truffle","void_frostberry"};
    static net.minecraft.world.item.Item ingredient(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,id));
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        expose(event, Capabilities.ItemHandler.BLOCK, MachineEntity::items);
        expose(event, Capabilities.EnergyStorage.BLOCK, MachineEntity::energy);
    }

    private static <T> void expose(RegisterCapabilitiesEvent event,
            net.neoforged.neoforge.capabilities.BlockCapability<T, net.minecraft.core.Direction> cap,
            java.util.function.Function<MachineEntity,T> get) {
        event.registerBlockEntity(cap, TYPE.get(), (m, side) ->
                Footprint.ports(m.role,0,side) ? get.apply(m) : null);
        event.registerBlockEntity(cap, PROXY_TYPE.get(), (proxy, side) -> {
            var m = proxy.controller();
            return m != null && Footprint.ports(m.role,proxy.getBlockPos().getY()-m.getBlockPos().getY(),side)
                    ? get.apply(m) : null;
        });
    }
}
