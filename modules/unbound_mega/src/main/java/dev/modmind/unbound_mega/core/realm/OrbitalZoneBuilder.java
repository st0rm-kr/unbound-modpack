package dev.modmind.unbound_mega.core.realm;

import dev.modmind.unbound_mega.core.MegaServer;
import dev.modmind.unbound_mega_api.compat.UnboundPort;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.ChatFormatting;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static dev.modmind.unbound_mega.core.realm.OrbitalZones.*;

public final class OrbitalZoneBuilder {
    private final MegaServer engine;
    private final UnboundPort port;
    private final Set<BlockPos> pressurized = new HashSet<>();

    public OrbitalZoneBuilder(MegaServer engine, UnboundPort port) {
        this.engine = engine;
        this.port = port;
    }

    private void announce(ServerLevel world, MegastructureDef def, int stage) {
        int total = def.stages().size();
        boolean done = stage == total;
        var title = Component.literal(done ? "宇宙巨构正式落成" : "[ 巨构阶段完工 ]").withStyle(ChatFormatting.GOLD);
        if (done) title.withStyle(ChatFormatting.BOLD);
        var name = Component.translatableWithFallback(def.id().toLanguageKey("mega"), def.id().getPath());
        if (def.id().getPath().startsWith("project/")) {
            var body=port.listAllTargets().stream().filter(b->b.id().equals(def.hostBody())).findFirst();
            name=Component.translatableWithFallback(body.map(b->b.displayNameKey()).orElse(""),def.hostBody().getPath())
                    .append(" · ").append(Component.translatable(def.type().toLanguageKey("blueprint")));
        }
        var subtitle = name.copy().append(done ? " · 全服正式上线" : " · 阶段 "+stage+"/"+total+" 就绪")
                .withColor(done ? 0xffedc4 : 0x60edff);
        String top = engine.state().view(def.id()).contributors().values().stream()
                .sorted((a,b) -> Long.compare(b.score(),a.score())).limit(3)
                .map(c -> c.name()+" ("+c.score()+")").collect(java.util.stream.Collectors.joining(", "));
        String feature = switch (def.type().getPath()) {
            case "dyson_ring" -> "戴森电网";
            case "stellar_forge" -> "恒星锻造";
            case "ringworld" -> done ? "环世界维度开放着陆" : "环带骨架施工";
            case "orbital_hub" -> done ? "轨道停靠" : "太空电梯";
            default -> done ? "自动采矿" : "太空电梯";
        };
        var chat = name.copy().withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" · 阶段 "+stage+"/"+total+" · "+feature).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" · 贡献 "+(top.isEmpty() ? "-" : top)).withStyle(ChatFormatting.YELLOW));
        for (var player : world.getServer().getPlayerList().getPlayers()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(12,75,22));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
            player.sendSystemMessage(chat);
            player.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .85f, .85f);
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .7f, 1f);
            if (done) player.playNotifySound(SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, .55f, .85f);
        }
    }

    public void install(IEventBus bus) {
        bus.addListener((BlockEvent.BreakEvent event) -> {
            if (!event.getPlayer().isCreative() && protectedAt(event.getLevel(), event.getPos())) event.setCanceled(true);
        });
        bus.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.isCreative()) return;
            if (protectedAt(event.getLevel(), event.getPos(),false) || event instanceof BlockEvent.EntityMultiPlaceEvent multi
                    && multi.getReplacedBlockSnapshots().stream().anyMatch(block -> protectedAt(event.getLevel(), block.getPos(),false))) {
                event.setCanceled(true);
            }
        });
        bus.addListener((ExplosionEvent.Detonate event) -> {
            if (event.getLevel().dimension() == DIMENSION) event.getAffectedBlocks().removeIf(pos -> protectedAt(event.getLevel(), pos));
        });
        bus.addListener(this::rescue);
    }

    public MegastructureDef at(BlockPos pos) {
        for (var def : engine.definitions()) if (contains(def, pos)) return def;
        return null;
    }

    private boolean protectedAt(LevelReader level, BlockPos pos) {
        return protectedAt(level,pos,true);
    }

    private boolean protectedAt(LevelReader level, BlockPos pos, boolean followProxy) {
        if (!(level instanceof ServerLevel world) || world.dimension() != DIMENSION) return false;
        if (followProxy && world.getBlockEntity(pos) instanceof dev.modmind.unbound_mega.machine.MultiblockProxyEntity proxy)
            pos = proxy.controllerPos();
        var def = at(pos);
        if (def == null) return true;
        if (StationLayout.forDef(def).isProtectedElevatorPos(center(def), pos)) return true;
        if (!buildable(def, pos)) return true;
        int stage = engine.state().view(def.id()).currentStage();
        return stage == 0;
    }

    private void rescue(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != DIMENSION
                || player.getY() >= 24) return;
        if (player.getVehicle() instanceof dev.modmind.unbound_mega.machine.ElevatorCabinEntity || player.isPassenger()) return;
        var def = at(player.blockPosition());
        if (def == null || engine.state().view(def.id()).currentStage() == 0) {
            var home = player.server.overworld();
            move(player, home, home.getSharedSpawnPos().above());
        } else {
            var layout = StationLayout.forDef(def);
            var deck = layout.arrivalPos(center(def));
            if (!dev.modmind.unbound_mega.core.travel.TravelNetwork.safe(player.serverLevel(), deck)) deck = layout.berthPos(center(def));
            if (!dev.modmind.unbound_mega.core.travel.TravelNetwork.safe(player.serverLevel(), deck)) deck = center(def).above();
            move(player, player.serverLevel(), deck, layout.arrivalYaw(), 5);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("station.unbound_mega.rescue")
                    .withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
    }

    public static void move(ServerPlayer player, ServerLevel world, BlockPos feet) {
        move(player, world, feet, player.getYRot(), 0);
    }

    public static void move(ServerPlayer player, ServerLevel world, BlockPos feet, float yaw, float pitch) {
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.teleportTo(world, feet.getX() + .5, feet.getY(), feet.getZ() + .5, yaw, pitch);
        player.hurtMarked = true;
    }

    public void pressurize(ServerLevel world, MegastructureDef def) {
        var core = center(def);
        double radius = Math.max(def.zone().pressurizedRadius(), StationLayout.forDef(def).pressurizedRadius());
        port.maintainPressurizedSphere(world, core, Vec3.atCenterOf(core), radius);
        pressurized.add(core);
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> STATION =
            net.minecraft.server.level.TicketType.create("unbound_mega:station", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
    private final java.util.Set<net.minecraft.world.level.ChunkPos> tickets = new java.util.HashSet<>();

    private void reconcile(ServerLevel world, java.util.Set<net.minecraft.world.level.ChunkPos> needed) {
        var source = world.getChunkSource();
        tickets.removeIf(chunk -> {
            if (needed.contains(chunk)) return false;
            source.removeRegionTicket(STATION,chunk,2,chunk,true);
            return true;
        });
        for (var chunk : needed) if (tickets.add(chunk)) source.addRegionTicket(STATION,chunk,2,chunk,true);
    }

    public void release(MinecraftServer server) {
        var level = server.getLevel(DIMENSION);
        if (level != null) pressurized.forEach(pos -> port.releasePressurizedSphere(level, pos));
        if (level != null) reconcile(level,java.util.Set.of());
        tickets.clear();
        pressurized.clear();
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            dev.modmind.unbound_mega.compat.create.StationCreateElevators.clearPending();
        }
    }

    public void tick(MinecraftServer server) {
        var world = server.getLevel(DIMENSION);
        if (world == null) return;
        var needed = new java.util.HashSet<net.minecraft.world.level.ChunkPos>();
        for (var def : engine.definitions()) if (engine.state().commissioned(def.id())
                && engine.state().view(def.id()).currentStage()>0
                && !"ringworld".equals(def.type().getPath())) {
            var core = center(def);
            var c = new net.minecraft.world.level.ChunkPos(core);
            for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) needed.add(new net.minecraft.world.level.ChunkPos(c.x+x,c.z+z));
            var layout = StationLayout.forDef(def);
            for (var mp : new BlockPos[]{layout.elevatorTerminalPos(core), layout.dropSenderPos(core),
                    layout.harvesterCorePos(core), layout.stellarForgeCorePos(core)}) {
                if (mp != null) needed.add(new net.minecraft.world.level.ChunkPos(mp));
            }
            if (layout.elevatorShafts() != null) {
                for (var shaft : layout.elevatorShafts()) {
                    needed.add(new net.minecraft.world.level.ChunkPos(layout.shaftWorldPos(core, shaft, shaft.minLocalY())));
                }
            }
        }
        reconcile(world,needed);
        tickCreateElevators(world);
        for (var def : engine.definitions()) {
            var state = engine.state().view(def.id());
            if (!state.unlocked() || engine.types.get(def) == null) continue;
            int stage = state.currentStage();
            if (stage > 0 && world.hasChunkAt(center(def)) && !retrofit(world, def, stage)) continue;
            if (stage < def.stages().size()) {
                var next = def.stages().get(stage);
                if (next.requirements().stream().allMatch(req -> state.deliveredMaterials().getOrDefault(req.item(), 0L) >= req.count())
                        && assemble(world, def, stage) && engine.state().recordCompletedStage(def, stage + 1))
                    announce(world, def, stage + 1);
            }
            var core = center(def);
            if (!"ringworld".equals(def.type().getPath()) && engine.state().view(def.id()).currentStage() > 0 && (world.hasChunkAt(core)
                    || world.players().stream().anyMatch(player -> contains(def,player.blockPosition())))) {
                pressurize(world, def);
            } else if (pressurized.remove(core)) port.releasePressurizedSphere(world, core);
        }
    }

    public boolean complete(ServerLevel world, MegastructureDef def) {
        if (world == null || engine.types.get(def) == null) return false;
        var state = engine.state();
        state.unlock(def.id());
        if (!retrofit(world, def, state.view(def.id()).currentStage())) return false;
        while (state.view(def.id()).currentStage() < def.stages().size()) {
            if (!state.completeDebugStage(def, state.view(def.id()).currentStage(),
                    index -> assemble(world, def, index))) return false;
            announce(world, def, state.view(def.id()).currentStage());
        }
        return true;
    }

    // Only the bundled station templates use a two-block keel below the lobby datum.
    private static boolean station(MegastructureDef def, int stage) {
        var id = def.stages().get(stage).structure();
        return id.getNamespace().equals("unbound_mega") && STATIONS.contains(id.getPath());
    }

    private static final Set<String> STATIONS = Set.of("drill/shaft","drill/well","wormhole/ring","wormhole/tap","hub/deck","hub/canopy","moon/ring","moon/well",
            "mercury/ring","mercury/well","mars/ring","mars/well","jupiter/ring","jupiter/well",
            "sun/ring","sun/frame","sun/dome","forge/constraint","forge/chamber","forge/sanctum");

    private boolean retrofit(ServerLevel world, MegastructureDef def, int stage) {
        if ("ringworld".equals(def.type().getPath())) return true;
        if (stage == 0 || !station(def, 0)) return true;
        var core = center(def);
        int slot = def.zone().slotIndex();
        if (!engine.state().hardScifiUpgraded(slot) && world.hasChunkAt(core)) {
            if (upgradeHardScifi(world, def, stage, core)) {
                engine.state().markHardScifiUpgraded(slot);
                engine.state().markSpaceCityUpgraded(slot);
                engine.state().markStationSealed(slot);
            }
            return true;
        }
        var layout = StationLayout.forDef(def);
        if (world.isEmptyBlock(layout.arrivalPos(core).below()) && world.isEmptyBlock(core)) {
            if (!assemble(world, def, 0)) return false;
        }
        placeStationMachines(world, def, layout);
        if (!engine.state().createElevatorsUpgraded(slot) && world.hasChunkAt(core)) {
            if (installCreateElevators(world, core, layout)) {
                engine.state().markCreateElevatorsUpgraded(slot);
            }
        }
        if (solarStation(def) && world.hasChunkAt(core)) stripSolarUtilities(world, core);
        return true;
    }

    private boolean upgradeHardScifi(ServerLevel world, MegastructureDef def, int stage, BlockPos core) {
        var layout = StationLayout.forDef(def);
        if (world.getStructureManager().get(layout.template()).isEmpty()) return false;
        // Clear legacy compact box-station structure & old station core machines before installing the new hard-sci-fi megastructure.
        for (var pos : BlockPos.betweenClosed(core.offset(-64, -12, -64), core.offset(64, 72, 64))) {
            var state = world.getBlockState(pos);
            if (state.isAir()) continue;
            var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (id.getNamespace().equals("unbound")
                    || id.getNamespace().equals("unbound_mega") && isCoreStationMachine(id.getPath())) {
                world.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return assemble(world, def, 0);
    }

    private void placeStationMachines(ServerLevel world, MegastructureDef def, StationLayout layout) {
        var core = center(def);
        if (!solarStation(def)) {
            installMachine(world, layout.elevatorTerminalPos(core), dev.modmind.unbound_mega.machine.Machines.Role.SPACE_ELEVATOR_TERMINAL);
            installMachine(world, layout.dropSenderPos(core), dev.modmind.unbound_mega.machine.Machines.Role.ORBITAL_DROP_SENDER);
        }
        installMachine(world, layout.harvesterCorePos(core), dev.modmind.unbound_mega.machine.Machines.Role.ORBITAL_HARVESTER_CORE);
        installMachine(world, layout.stellarForgeCorePos(core), dev.modmind.unbound_mega.machine.Machines.Role.STELLAR_FORGE_CORE);
    }

    private static void installMachine(ServerLevel world, BlockPos pos, dev.modmind.unbound_mega.machine.Machines.Role role) {
        if (pos == null) return;
        world.getChunkAt(pos);
        var block = BuiltInRegistries.BLOCK.get(
                ResourceLocation.fromNamespaceAndPath("unbound_mega", role.name().toLowerCase(java.util.Locale.ROOT)));
        if (block == Blocks.AIR) return;
        if (world.getBlockState(pos).is(block)) {
            dev.modmind.unbound_mega.machine.MachineBlock.fill(world, pos, role);
            return;
        }
        if (world.setBlock(pos, block.defaultBlockState(), 3)) {
            dev.modmind.unbound_mega.machine.MachineBlock.fill(world, pos, role);
        }
    }

    private static boolean isCoreStationMachine(String path) {
        return path.equals("space_elevator_terminal") || path.equals("orbital_drop_sender")
                || path.equals("orbital_harvester_core") || path.equals("stellar_forge_core")
                || path.equals("multiblock_proxy") || path.equals("quantum_elevator");
    }

    private static boolean solarStation(MegastructureDef def) {
        String type = def.type().getPath();
        return type.equals("dyson_ring") || type.equals("stellar_forge");
    }

    private static boolean isSolarRemovedBlock(net.minecraft.world.level.block.state.BlockState state) {
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("unbound_mega") && (id.getPath().equals("space_elevator_terminal") || id.getPath().equals("orbital_drop_sender"));
    }

    private static void stripSolarUtilities(ServerLevel world, BlockPos core) {
        // Dyson Control Hub & Stellar Forge orbit the Sun with no planetary elevator or orbital drop shaft.
        for (var pos : BlockPos.betweenClosed(core.offset(-14, -1, -14), core.offset(14, 10, 16))) {
            var state = world.getBlockState(pos);
            if (isSolarRemovedBlock(state)) {
                var controller = pos.immutable();
                // Clear any multiblock proxy blocks pointing to this removed machine first.
                for (var near : BlockPos.betweenClosed(controller.offset(-3, -1, -3), controller.offset(3, 5, 3))) {
                    if (world.getBlockEntity(near) instanceof dev.modmind.unbound_mega.machine.MultiblockProxyEntity proxy
                            && controller.equals(proxy.controllerPos())) {
                        world.setBlock(near, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
                world.setBlock(controller, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static boolean sealShell(ServerLevel world, MegastructureDef def, BlockPos core) {
        var blocks = BuiltInRegistries.BLOCK;
        var plate = blocks.getOptional(ResourceLocation.parse("unbound:orbital_plate")).orElse(null);
        var door = blocks.getOptional(ResourceLocation.parse("unbound:airlock_door")).orElse(null);
        if (plate == null || door == null) return false;
        boolean solar = def.stages().getFirst().structure().getPath().equals("sun/ring");
        // betweenClosed reuses its cursor. Resolve adjacent chunks only during this migration.
        for (var pos : BlockPos.betweenClosed(core.offset(-21,-2,-15), core.offset(21,18,15))) {
            var state = world.getBlockState(pos);
            if (state.isAir()) continue;
            var id = blocks.getKey(state.getBlock());
            if (!id.getNamespace().equals("unbound")) continue;
            switch (id.getPath()) {
                case "deck_rib", "deck_conduit", "astral_beam" -> {
                    if (!world.setBlock(pos, plate.defaultBlockState(), 2)) return false;
                }
                case "astral_truss" -> {
                    // Only the old solar shell used these open-ended ribs. Preserve player builds.
                    if (solar && !buildable(def, pos) && !world.setBlock(pos, plate.defaultBlockState(), 2)) return false;
                }
                case "airlock_door" -> {
                    if (pos.getY() == core.getY()+2 && world.getBlockState(pos.below()).is(door)
                            && !world.setBlock(pos, Blocks.AIR.defaultBlockState(), 2)) return false;
                }
            }
        }
        return true;
    }

    private static void join(ServerLevel world, BlockPos pos) {
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(world.getBlockState(pos).getBlock());
        if (id.getNamespace().equals("unbound") && switch (id.getPath()) {
            case "glassplast", "astral_glass", "ring_glass", "searing_glass" -> true;
            default -> false;
        }) world.removeBlock(pos, false);
    }

    private boolean assemble(ServerLevel world, MegastructureDef def, int stage) {
        if ("ringworld".equals(def.type().getPath())) return true;
        boolean bundled = station(def, stage);
        var layout = StationLayout.forDef(def);
        var templateId = bundled ? layout.template() : def.stages().get(stage).structure();
        var template = world.getStructureManager().get(templateId).orElse(null);
        if (template == null) return false;
        var size = template.getSize();
        if (size.getX() > STRIDE || size.getZ() > STRIDE || size.getY() > 256) return false;
        var core = center(def);
        var corner = bundled ? layout.cornerPos(core) : core.offset(-size.getX() / 2, 0, -size.getZ() / 2);
        var settings = new StructurePlaceSettings().setIgnoreEntities(true).addProcessor(new StructureProcessor() {
            @Override
            public StructureTemplate.StructureBlockInfo process(LevelReader level, BlockPos origin, BlockPos pivot,
                    StructureTemplate.StructureBlockInfo raw, StructureTemplate.StructureBlockInfo placed,
                    StructurePlaceSettings settings, StructureTemplate source) {
                if (!contains(def, placed.pos()) || level.isOutsideBuildHeight(placed.pos())) return null;
                if (placed.state().isAir() || placed.state().is(Blocks.STRUCTURE_VOID)) return null;
                if (solarStation(def) && isSolarRemovedBlock(placed.state())) return null;
                return level.getBlockState(placed.pos()).isAir() ? placed : null;
            }

            @Override protected StructureProcessorType<?> getType() { return StructureProcessorType.BLOCK_IGNORE; }
        });
        if (!bundled || stage == 0 || world.isEmptyBlock(layout.arrivalPos(core).below())) {
            if (!template.placeInWorld(world, corner, corner, settings, world.random, 2)) return false;
        }
        if (bundled) {
            placeStationMachines(world, def, layout);
            if (installCreateElevators(world, core, layout)) {
                engine.state().markCreateElevatorsUpgraded(def.zone().slotIndex());
            }
            engine.state().markHardScifiUpgraded(def.zone().slotIndex());
            engine.state().markSpaceCityUpgraded(def.zone().slotIndex());
            engine.state().markStationSealed(def.zone().slotIndex());
        }
        return true;
    }

    private static boolean installCreateElevators(ServerLevel world, BlockPos core, StationLayout layout) {
        if (!net.neoforged.fml.ModList.get().isLoaded("create")) return false;
        return dev.modmind.unbound_mega.compat.create.StationCreateElevators.installAll(world, core, layout);
    }

    private static void tickCreateElevators(ServerLevel world) {
        if (!net.neoforged.fml.ModList.get().isLoaded("create")) return;
        dev.modmind.unbound_mega.compat.create.StationCreateElevators.tick(world);
    }
}
