package dev.modmind.unbound_mega.orbit;

import dev.modmind.unbound_mega.compat.create.Turbine;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public class Surface extends Block implements EntityBlock {
    public enum Kind {
        ORBITAL_SUPPLY_PORT(0), WARP_BEACON(0), ANTIGRAV_PYLON(500), MINI_SUN_LAMP(200),
        SHIELD_DOME_PYLON(2000), ORBITAL_STRESS_TURBINE(4000), SHIP_SERVICE_PYLON(1000);
        final int cost;
        Kind(int cost) { this.cost = cost; }
    }
    public final Kind kind;
    public static final String ID = "unbound_mega";
    public static final ResourceLocation CALLER = ResourceLocation.fromNamespaceAndPath(ID,"orbital_caller");
    public static Supplier<BlockEntityType<Station>> type;
    public static boolean caller(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(CALLER); }
    public static void register(IEventBus bus) {
        var blocks = DeferredRegister.createBlocks(ID);
        var items = DeferredRegister.createItems(ID);
        DeferredRegister<BlockEntityType<?>> entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
        for (var kind : Kind.values()) {
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            if (kind == Kind.ORBITAL_STRESS_TURBINE && ModList.get().isLoaded("create")) {
                Turbine.register(name,blocks,items,entities,bus);
            } else items.registerSimpleBlockItem(blocks.register(name, () -> new Surface(kind)));
        }
        type = entities.register("surface_station", () -> BlockEntityType.Builder.of(Station::new,
                blocks.getEntries().stream().map(Supplier::get).filter(Surface.class::isInstance).toArray(Block[]::new)).build(null));
        blocks.register(bus);
        items.register(bus);
        entities.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,type.get(),
                (station,side) -> station.kind.cost == 0 ? null : station.cell));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                items.getEntries().forEach(item -> event.accept(item.get()));
                event.accept(BuiltInRegistries.ITEM.get(CALLER));
            }
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener(AntigravNetwork::tick);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::explosion);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::detonate);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::blockSpawn);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::protectDamage);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::protectDamagePre);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::protectEffects);
        game.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, Station::blockGriefing);
        game.addListener(IonStrike::placed);
        game.addListener(IonStrike::broken);
        Caller.register(bus,game);
    }
    Surface(Kind kind) {
        super(Properties.of().strength(4,12).noOcclusion().lightLevel(state -> state.getValue(BlockStateProperties.LIT)
                ? kind == Kind.MINI_SUN_LAMP ? 15 : 10 : 0));
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,kind.cost == 0));
    }
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(BlockStateProperties.LIT);
    }
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Station(pos,state); }
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> actual) {
        return !level.isClientSide && actual == type.get() ? (world,pos,block,be) -> ((Station)be).tick((ServerLevel)world) : null;
    }
    protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Station station) station.use(server);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moved) {
        if (!next.is(this) && level instanceof ServerLevel world) GlobalSupplyNetwork.get(world).remove(GlobalPos.of(world.dimension(),pos));
        super.onRemove(state,level,pos,next,moved);
    }
}
