package dev.modmind.unbound_mega.core;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.modmind.unbound_mega.core.realm.OrbitalZoneBuilder;
import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import static net.minecraft.commands.Commands.*;

public final class MegaCommands {
    private MegaCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, MegaServer engine) {
        var root = literal("ubmega").requires(source -> source.hasPermission(2));
        root.then(literal("status").executes(ctx -> {
            for (var def : engine.definitions()) {
                var state = engine.state().view(def.id());
                ctx.getSource().sendSuccess(() -> Component.literal(def.id() + (state.unlocked() ? " 已解锁 " : " 未解锁 ")
                        + state.currentStage() + "/" + def.stages().size()), false);
            }
            return engine.definitions().size();
        }));
        for (String op : new String[]{"unlock", "complete", "tp"}) {
            var branch = literal(op);
            if (!op.equals("tp")) branch.then(literal("all").executes(ctx -> run(engine, ctx.getSource(), op, null)));
            branch.then(argument("mega_id", ResourceLocationArgument.id())
                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                            engine.definitions().stream().map(MegastructureDef::id), builder))
                    .executes(ctx -> run(engine, ctx.getSource(), op,
                            resolve(ctx.getArgument("mega_id", ResourceLocation.class)))));
            root.then(branch);
        }
        root.then(literal("discover_all").executes(ctx -> {
            var targets = engine.port().listAllTargets();
            targets.forEach(target -> engine.state().discover(target.id()));
            ctx.getSource().sendSuccess(() -> Component.literal("Indexed: "+targets.size()),true);
            return targets.size();
        }));
        root.then(literal("complete_all").executes(ctx -> run(engine,ctx.getSource(),"complete",null)));
        root.then(literal("ringworld").executes(ctx -> teleportRingworld(ctx.getSource())));
        root.then(literal("commission").then(argument("target",ResourceLocationArgument.id())
                .suggests((ctx,builder) -> SharedSuggestionProvider.suggestResource(engine.port().listAllTargets().stream().map(body -> body.id()),builder))
                .then(argument("orbit",com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((ctx,builder) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(dev.modmind.unbound_mega_api.definition.OrbitRole.values()).map(Enum::name),builder))
                .then(argument("blueprint",ResourceLocationArgument.id()).executes(ctx -> {
                    var target = ctx.getArgument("target",ResourceLocation.class);
                    if (target.getNamespace().equals("minecraft")) target = ResourceLocation.fromNamespaceAndPath("unbound",target.getPath());
                    for (var orbit : dev.modmind.unbound_mega_api.definition.OrbitRole.values()) {
                        if (orbit.name().equalsIgnoreCase(ctx.getArgument("orbit",String.class)) && engine.commission(ctx.getSource().getPlayerOrException(),target,orbit,
                                resolve(ctx.getArgument("blueprint",ResourceLocation.class)))) return 1;
                    }
                    ctx.getSource().sendFailure(Component.translatable("mega.unbound_mega.rejected"));
                    return 0;
                })))));
        dispatcher.register(root);
    }

    public static ResourceLocation resolve(ResourceLocation id) {
        return id.getNamespace().equals("minecraft") ? ResourceLocation.fromNamespaceAndPath("unbound_mega", id.getPath()) : id;
    }

    private static int teleportRingworld(CommandSourceStack source) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        var ringworld = source.getServer().getLevel(dev.modmind.unbound_mega.core.realm.RingworldZones.DIMENSION);
        if (ringworld == null) {
            source.sendFailure(Component.literal("环世界维度尚未加载，请重启存档或检查数据包"));
            return 0;
        }
        var feet = dev.modmind.unbound_mega.core.realm.RingworldZones.SPAWN;
        ringworld.getChunkAt(feet);
        OrbitalZoneBuilder.move(player, ringworld, feet, 0, -12);
        TravelNetwork.sync(player);
        source.sendSuccess(() -> Component.literal("已跃迁至 环世界巨构 · 抵达穹顶广场"), true);
        return 1;
    }

    private static int run(MegaServer engine, CommandSourceStack source, String op, ResourceLocation id)
            throws CommandSyntaxException {
        if (op.equals("tp") && dev.modmind.unbound_mega.core.realm.RingworldZones.ID.equals(id)) {
            return teleportRingworld(source);
        }
        var world = source.getServer().getLevel(OrbitalZones.DIMENSION);
        var actor = source.getPlayer();
        var actorId = actor != null ? actor.getUUID() : new java.util.UUID(0L, 0L);
        if (op.equals("complete") && id == null) {
            // Discover all celestial targets & ensure all base megastructures + Mantle Drill + Void Rift Tap are commissioned!
            engine.port().listAllTargets().forEach(target -> engine.state().discover(target.id()));
            for (var def : engine.definitions()) {
                engine.ensureCommissioned(def, actorId);
            }
            if (actor != null) {
                boolean hasDrill = engine.definitions().stream().anyMatch(d -> d.type().getPath().equals("mantle_drill"));
                if (!hasDrill) {
                    engine.commission(actor, ResourceLocation.parse("unbound_mega:nether_depths"),
                            dev.modmind.unbound_mega_api.definition.OrbitRole.MANTLE_PIERCE,
                            ResourceLocation.parse("unbound_mega:mantle_drill"));
                }
                boolean hasRift = engine.definitions().stream().anyMatch(d -> d.type().getPath().equals("wormhole_tap"));
                if (!hasRift) {
                    engine.commission(actor, ResourceLocation.parse("unbound_mega:end_rift"),
                            dev.modmind.unbound_mega_api.definition.OrbitRole.RIFT_SIPHON,
                            ResourceLocation.parse("unbound_mega:wormhole_tap"));
                }
            }
            // Fill Dyson solar sails & structural nodes to 100% full swarm!
            engine.state().setSolarSails(Math.max(10_000L, engine.state().solarSails()));
            engine.state().setNodeProgress(dev.modmind.unbound_mega.core.type.DysonRing.ID,
                    Math.max(2_000L, engine.state().nodeProgress(dev.modmind.unbound_mega.core.type.DysonRing.ID)));
            try {
                var dysonPort = engine.dyson();
                if (dysonPort != null && dysonPort != engine.state()) {
                    dysonPort.setSolarSails(Math.max(10_000L, dysonPort.solarSails()));
                    dysonPort.setNodeProgress(dev.modmind.unbound_mega.core.type.DysonRing.ID,
                            Math.max(2_000L, dysonPort.nodeProgress(dev.modmind.unbound_mega.core.type.DysonRing.ID)));
                }
            } catch (RuntimeException ignored) {}
            engine.sampleDyson();
        }
        int matched = 0, done = 0;
        for (var def : engine.definitions()) {
            if (id != null && !def.id().equals(id)) continue;
            matched++;
            if (op.equals("unlock")) engine.state().unlock(def.id());
            else if (op.equals("complete")) {
                engine.ensureCommissioned(def, actorId);
                if (!engine.zones().complete(world, def)) {
                    source.sendFailure(Component.literal("拼装失败 " + def.id() + "，请检查轨道维度和阶段模板"));
                    continue;
                }
            } else {
                var player = source.getPlayerOrException();
                var layout = dev.modmind.unbound_mega.core.realm.StationLayout.forDef(def);
                var feet = layout.arrivalPos(OrbitalZones.center(def));
                if (world == null || engine.state().view(def.id()).currentStage() == 0) {
                    source.sendFailure(Component.literal("大厅尚未建成 " + id));
                    return 0;
                }
                world.getChunkAt(feet);
                if (!TravelNetwork.safe(world, feet)) {
                    var berth = layout.berthPos(OrbitalZones.center(def));
                    world.getChunkAt(berth);
                    if (TravelNetwork.safe(world, berth)) feet = berth;
                    else {
                        source.sendFailure(Component.literal("大厅入口被阻挡 " + id));
                        return 0;
                    }
                }
                engine.zones().pressurize(world, def);
                OrbitalZoneBuilder.move(player, world, feet, layout.arrivalYaw(), 5);
                TravelNetwork.sync(player);
            }
            source.sendSuccess(() -> Component.literal(op + " " + def.id() + " 已完成"), true);
            done++;
        }
        if (op.equals("complete") && id == null) {
            engine.sampleDyson();
            source.getServer().getPlayerList().getPlayers().forEach(TravelNetwork::sync);
            source.sendSuccess(() -> Component.literal("戴森云太阳帆已补满至 10,000，结构节点已补满至 2,000（含地幔钻井与虚空裂隙）"), true);
        }
        if (matched == 0) source.sendFailure(Component.literal("未找到巨构 " + id));
        return done;
    }
}
