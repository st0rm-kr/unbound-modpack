package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega_api.definition.OrbitRole;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import java.util.function.Consumer;

public final class CosmosNetwork {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> key(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.parse("unbound_mega:"+name));
    }
    public record TerminalPayload(BlockPos pos, ResourceLocation project) implements CustomPacketPayload {
        public static final Type<TerminalPayload> TYPE = key("terminal");
        public Type<TerminalPayload> type() { return TYPE; }
    }
    public record CommissionPayload(BlockPos pos, ResourceLocation target, OrbitRole orbit, ResourceLocation blueprint) implements CustomPacketPayload {
        public static final Type<CommissionPayload> TYPE = key("commission");
        public Type<CommissionPayload> type() { return TYPE; }
    }
    public record FocusProjectPayload(BlockPos pos, ResourceLocation id) implements CustomPacketPayload {
        public static final Type<FocusProjectPayload> TYPE = key("focus");
        public Type<FocusProjectPayload> type() { return TYPE; }
    }
    public record CosmosSyncPayload(BlockPos pos, CompoundTag data) implements CustomPacketPayload {
        public static final Type<CosmosSyncPayload> TYPE = key("cosmos");
        public Type<CosmosSyncPayload> type() { return TYPE; }
    }
    public record ConfigureLogisticsPayload(BlockPos pos, LogisticsMode mode, String channel) implements CustomPacketPayload {
        public static final Type<ConfigureLogisticsPayload> TYPE = key("configure");
        public Type<ConfigureLogisticsPayload> type() { return TYPE; }
    }
    public record ChannelPeersPayload(BlockPos pos, CompoundTag data) implements CustomPacketPayload {
        public static final Type<ChannelPeersPayload> TYPE = key("peers");
        public Type<ChannelPeersPayload> type() { return TYPE; }
    }
    public record ShuttleFlightPayload(BlockPos fromPos, BlockPos toPos, ResourceLocation itemId, int count) implements CustomPacketPayload {
        public static final Type<ShuttleFlightPayload> TYPE = key("flight");
        public Type<ShuttleFlightPayload> type() { return TYPE; }
    }
    public record RayGridSyncPayload(BlockPos pos, CompoundTag data) implements CustomPacketPayload {
        public static final Type<RayGridSyncPayload> TYPE = key("ray_grid_sync");
        public Type<RayGridSyncPayload> type() { return TYPE; }
    }
    public record RayGridActionPayload(BlockPos pos, int action, long targetPos) implements CustomPacketPayload {
        public static final Type<RayGridActionPayload> TYPE = key("ray_grid_action");
        public Type<RayGridActionPayload> type() { return TYPE; }
    }
    public static Consumer<CosmosSyncPayload> show = packet -> {};
    public static Consumer<ShuttleFlightPayload> shuttle = packet -> {};
    public static Consumer<RayGridSyncPayload> rayGrid = packet -> {};
    public static ChannelPeersPayload channelPeers;

    private static boolean valid(ServerPlayer player, BlockPos pos, Machines.Role role) {
        return player.isAlive() && !player.isSpectator() && player.canInteractWithBlock(pos,3)
                && player.level().hasChunkAt(pos) && player.level().getBlockEntity(pos) instanceof MachineEntity machine && machine.role==role;
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        var registry = event.registrar("2");
        registry.playToServer(TerminalPayload.TYPE,StreamCodec.<FriendlyByteBuf,TerminalPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeNullable(msg.project,FriendlyByteBuf::writeResourceLocation);
        },buf -> new TerminalPayload(buf.readBlockPos(),buf.readNullable(FriendlyByteBuf::readResourceLocation))),(msg,ctx) -> {
            var player = (ServerPlayer)ctx.player();
            if (msg.project==null) {
                if (valid(player,msg.pos,Machines.Role.COMMAND_HOLOTABLE)) sync(player,msg.pos,true);
            } else if (player.containerMenu instanceof MachineMenu menu && menu.pos.equals(msg.pos)
                    && (menu.role==Machines.Role.MASS_LAUNCHER || menu.role==Machines.Role.ORBITAL_DROP_RECEIVER)
                    && valid(player,msg.pos,menu.role) && menu.stillValid(player) && menu.machine.choices().contains(msg.project)) {
                menu.machine.bind(msg.project,player);
                peers(player,menu.machine);
            }
        });
        registry.playToServer(CommissionPayload.TYPE,StreamCodec.<FriendlyByteBuf,CommissionPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeResourceLocation(msg.target); buf.writeEnum(msg.orbit); buf.writeResourceLocation(msg.blueprint);
        },buf -> new CommissionPayload(buf.readBlockPos(),buf.readResourceLocation(),buf.readEnum(OrbitRole.class),buf.readResourceLocation())),(msg,ctx) -> {
            var player = (ServerPlayer)ctx.player();
            if (!valid(player,msg.pos,Machines.Role.COMMAND_HOLOTABLE)) return;
            if (!ENGINE.commission(player,msg.target,msg.orbit,msg.blueprint)) player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("mega.unbound_mega.rejected"));
            sync(player,msg.pos,true);
        });
        registry.playToServer(FocusProjectPayload.TYPE,StreamCodec.<FriendlyByteBuf,FocusProjectPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeResourceLocation(msg.id);
        },buf -> new FocusProjectPayload(buf.readBlockPos(),buf.readResourceLocation())),(msg,ctx) -> {
            var player = (ServerPlayer)ctx.player();
            if (!valid(player,msg.pos,Machines.Role.COMMAND_HOLOTABLE)) return;
            ENGINE.state().toggleFocus(msg.id);
            sync(player,msg.pos,true);
        });
        registry.playToServer(ConfigureLogisticsPayload.TYPE,StreamCodec.<FriendlyByteBuf,ConfigureLogisticsPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeEnum(msg.mode); buf.writeUtf(msg.channel,32);
        },buf -> new ConfigureLogisticsPayload(buf.readBlockPos(),buf.readEnum(LogisticsMode.class),buf.readUtf(32))),(msg,ctx) -> {
            var player = (ServerPlayer)ctx.player();
            if (!valid(player,msg.pos,Machines.Role.PLANETARY_LOGISTICS_PAD) || msg.channel.chars().anyMatch(Character::isISOControl)
                    || !(player.containerMenu instanceof MachineMenu menu) || !menu.stillValid(player) || !menu.pos.equals(msg.pos)) return;
            menu.machine.configure(msg.mode,msg.channel);
            peers(player,menu.machine);
        });
        registry.playToClient(CosmosSyncPayload.TYPE,StreamCodec.<FriendlyByteBuf,CosmosSyncPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeNbt(msg.data);
        },buf -> new CosmosSyncPayload(buf.readBlockPos(),buf.readNbt())),(msg,ctx) -> show.accept(msg));
        registry.playToClient(ChannelPeersPayload.TYPE,StreamCodec.<FriendlyByteBuf,ChannelPeersPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeNbt(msg.data);
        },buf -> new ChannelPeersPayload(buf.readBlockPos(),buf.readNbt())),(msg,ctx) -> channelPeers=msg);
        registry.playToClient(ShuttleFlightPayload.TYPE,StreamCodec.<FriendlyByteBuf,ShuttleFlightPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.fromPos); buf.writeBlockPos(msg.toPos); buf.writeResourceLocation(msg.itemId); buf.writeVarInt(msg.count);
        },buf -> new ShuttleFlightPayload(buf.readBlockPos(),buf.readBlockPos(),buf.readResourceLocation(),buf.readVarInt())),(msg,ctx) -> shuttle.accept(msg));
        registry.playToClient(RayGridSyncPayload.TYPE,StreamCodec.<FriendlyByteBuf,RayGridSyncPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeNbt(msg.data);
        },buf -> new RayGridSyncPayload(buf.readBlockPos(),buf.readNbt())),(msg,ctx) -> rayGrid.accept(msg));
        registry.playToServer(RayGridActionPayload.TYPE,StreamCodec.<FriendlyByteBuf,RayGridActionPayload>of((buf,msg) -> {
            buf.writeBlockPos(msg.pos); buf.writeVarInt(msg.action); buf.writeLong(msg.targetPos);
        },buf -> new RayGridActionPayload(buf.readBlockPos(),buf.readVarInt(),buf.readLong())),(msg,ctx) -> {
            var player = (ServerPlayer)ctx.player();
            if (!valid(player,msg.pos,Machines.Role.STELLAR_RAY_RECEIVER)) return;
            var machine = (MachineEntity)player.level().getBlockEntity(msg.pos);
            if (machine == null) return;
            if (msg.action != 5) machine.handleRayGridAction(player.serverLevel(), msg.action, msg.targetPos);
            sendRayGrid(player, machine, true);
        });
    }
    public static void openRayGrid(ServerPlayer player, BlockPos pos) {
        if (player.level().getBlockEntity(pos) instanceof MachineEntity machine && machine.role == Machines.Role.STELLAR_RAY_RECEIVER) {
            sendRayGrid(player, machine, false);
        }
    }
    private static void sendRayGrid(ServerPlayer player, MachineEntity machine, boolean refresh) {
        var tag = machine.rayGridSnapshot(player.serverLevel());
        tag.putBoolean("refresh", refresh);
        PacketDistributor.sendToPlayer(player, new RayGridSyncPayload(machine.getBlockPos(), tag));
    }
    static void flight(ServerLevel level, BlockPos from, BlockPos to, ResourceLocation item, int count) {
        var msg = new ShuttleFlightPayload(from,to,item,count);
        for (var player : level.players()) if (from.closerToCenterThan(player.position(),256) || to.closerToCenterThan(player.position(),256))
            PacketDistributor.sendToPlayer(player,msg);
    }
    static void peers(ServerPlayer player,MachineEntity machine) {
        var tag = new CompoundTag();
        machine.telemetry(tag);
        tag.putInt("menu",player.containerMenu.containerId);
        if (machine.role!=Machines.Role.PLANETARY_LOGISTICS_PAD) {
            var names=new CompoundTag();
            for (var body:ENGINE.port().listAllTargets()) names.putString(body.id().toString(),body.displayNameKey());
            tag.put("names",names);
        }
        if (machine.role==Machines.Role.MASS_LAUNCHER || machine.role==Machines.Role.ORBITAL_DROP_RECEIVER
                || machine.role==Machines.Role.ORBITAL_DROP_SENDER) projects(tag,machine);
        if (machine.role==Machines.Role.PLANETARY_LOGISTICS_PAD) {
            tag.put("channels",GlobalLogisticsNetwork.get(player.serverLevel()).summary());
            tag.putString("channel",machine.channel());
            var list = new ListTag();
            for (var pad : GlobalLogisticsNetwork.get(player.serverLevel()).peers(machine.channel())) {
                if (!player.serverLevel().hasChunkAt(pad.pos())) continue;
                var peer = new CompoundTag();
                peer.putLong("pos",pad.pos().asLong());
                peer.putString("mode",pad.mode().name());
                list.add(peer);
            }
            tag.put("peers",list);
        }
        PacketDistributor.sendToPlayer(player,new ChannelPeersPayload(machine.getBlockPos(),tag));
    }
    static void open(ServerPlayer player,BlockPos pos) {
        sync(player,pos,false);
    }
    private static void projects(CompoundTag data, MachineEntity machine) {
        var projects = new ListTag();
        var choices = machine==null ? java.util.List.of() : machine.choices();
        for (var project : ENGINE.state().projects()) {
            var tag=new CompoundTag();
            tag.putString("id",project.id().toString());
            tag.putString("blueprint",project.blueprintType().toString());
            tag.putString("target",project.targetId().toString());
            tag.putString("orbit",project.orbitRole().name());
            tag.putBoolean("selectable",choices.contains(project.id()));
            var state=ENGINE.state().view(project.id());
            var pads=new ListTag();
            for (var pos : state.linkedReceivers()) {
                var pad=new CompoundTag();
                pad.putLong("pos",pos.pos().asLong());
                pad.putString("dim",pos.dimension().location().toString());
                pads.add(pad);
            }
            tag.put("pads",pads);
            for (var def : ENGINE.definitions()) if (def.id().equals(project.id())) {
                int stage=state.currentStage();
                tag.putInt("stage",stage);
                tag.putInt("total",def.stages().size());
                var missing=new CompoundTag();
                long total=0, left=0;
                if (stage<def.stages().size()) for (var req : def.stages().get(stage).requirements()) {
                    long count=req.count()-state.deliveredMaterials().getOrDefault(req.item(),0L);
                    total+=req.count();
                    if (count>0) { missing.putLong(req.item().toString(),count); left+=count; }
                }
                tag.put("missing",missing);
                tag.putDouble("fraction",total==0 ? 0 : 1.0-left/(double)total);
                break;
            }
            projects.add(tag);
        }
        data.put("projects",projects);
    }
    private static void sync(ServerPlayer player,BlockPos pos,boolean refresh) {
        var data = new CompoundTag();
        data.putBoolean("refresh",refresh);
        var systems = new ListTag();
        for (var system : ENGINE.port().listStarSystems()) {
            var tag = new CompoundTag();
            tag.putString("id",system.id().toString());
            tag.putString("key",system.displayNameKey());
            tag.putString("kind",system.domainKind().name());
            tag.putInt("order",system.order());
            systems.add(tag);
        }
        data.put("systems",systems);
        var targets = new ListTag();
        for (var body : ENGINE.port().listAllTargets()) {
            var tag = new CompoundTag();
            tag.putString("id",body.id().toString());
            tag.putString("system",body.systemId().toString());
            tag.putString("kind",body.kind().name());
            tag.putString("key",body.displayNameKey());
            tag.putString("sprite",body.textureHint());
            tag.putDouble("radius",body.orbitRadius());
            tag.putFloat("gravity",body.gravity());
            body.hostDimension().ifPresent(dim -> tag.putString("dimension",dim.toString()));
            targets.add(tag);
        }
        data.put("targets",targets);
        Throughput.snapshot(player.server,data);
        var online = new ListTag();
        for (var friend : player.server.getPlayerList().getPlayers()) {
            var location = new CompoundTag();
            location.putString("name",friend.getGameProfile().getName());
            var dim = friend.level().dimension();
            location.putString("dimension",dim.location().toString());
            var station = dim == dev.modmind.unbound_mega.core.realm.OrbitalZones.DIMENSION
                    ? ENGINE.zones().at(friend.blockPosition()) : null;
            if (station != null) {
                location.putString("stationId",station.id().toString());
                location.putString("bodyId",station.hostBody().toString());
            } else {
                dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl.location(friend)
                        .ifPresent(body -> location.putString("bodyId",body.toString()));
            }
            online.add(location);
        }
        data.put("players",online);
        var discovered = new CompoundTag();
        ENGINE.state().discoveredTargets().forEach(id -> discovered.putBoolean(id.toString(),true));
        data.put("discovered",discovered);
        projects(data,null);
        var preview=new CompoundTag();
        for (var def : ENGINE.definitions()) {
            var costs=new CompoundTag();
            for (var req : def.stages().getFirst().requirements()) costs.putLong(req.item().toString(),req.count());
            var type=def.type().getPath();
            if (!preview.contains(type)) preview.put(type,costs);
            preview.put(def.hostBody()+"|"+type,costs);
            if (def.id().getPath().equals("moon_harvester")) {
                preview.put("orbital_hub",costs);
                for (boolean drill : new boolean[]{true,false}) {
                    var domain = new CompoundTag();
                    for (var req : dev.modmind.unbound_mega.core.Projects.domainCosts(drill).getFirst())
                        domain.putLong(req.item().toString(),req.count());
                    preview.put(drill ? "mantle_drill" : "wormhole_tap",domain);
                }
            }
        }
        var rwPreview = new CompoundTag();
        for (var req : dev.modmind.unbound_mega.core.Projects.ringworldCosts().getFirst())
            rwPreview.putLong(req.item().toString(), req.count());
        preview.put("ringworld", rwPreview);
        data.put("preview",preview);
        if (ENGINE.state().focusedProject()!=null) data.putString("focus",ENGINE.state().focusedProject().toString());
        var reading = ENGINE.generation();
        data.putInt("power",reading.power());
        data.putInt("gridStage",reading.stage());
        data.putLong("sails",reading.sails());
        data.putLong("nodes",reading.nodes());
        data.putBoolean("hub",reading.stage()>=1 && reading.power()>0);
        var channels=new CompoundTag();
        for (var level : player.getServer().getAllLevels()) {
            var summary=GlobalLogisticsNetwork.get(level).summary();
            for (var key : summary.getAllKeys()) channels.putInt(level.dimension().location()+" / "+key,summary.getInt(key));
        }
        data.put("channels",channels);
        PacketDistributor.sendToPlayer(player,new CosmosSyncPayload(pos,data));
    }
}
