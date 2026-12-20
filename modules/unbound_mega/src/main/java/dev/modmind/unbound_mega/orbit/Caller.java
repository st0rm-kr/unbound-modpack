package dev.modmind.unbound_mega.orbit;

import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.*;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class Caller {
    public record Command(String op,String value,int index,int amount,long pos) implements CustomPacketPayload {
        static final Type<Command> TYPE=new Type<>(ResourceLocation.parse("unbound_mega:tactical_command"));
        public Type<Command> type() { return TYPE; }
        public void send() { PacketDistributor.sendToServer(this); }
    }
    public record View(CompoundTag data) implements CustomPacketPayload {
        static final Type<View> TYPE=new Type<>(ResourceLocation.parse("unbound_mega:tactical_view"));
        public Type<View> type() { return TYPE; }
    }
    public static Consumer<CompoundTag> display=tag -> {};
    private static final Map<UUID,Session> sessions=new HashMap<>();
    private static final List<IonStrike> strikes=new ArrayList<>();
    private static final String CHANNEL="unbound_mega:supply_channel";
    private static final String TIER="unbound_mega:armed";
    private static final String NOTICE="请在全息指挥台为当前星球建造轨道中枢，所需阶段 ";
    private record Destination(GlobalPos beacon,UUID friend) {}
    private static final class Session {
        List<Supply.Row> rows=List.of();
        List<Destination> targets=new ArrayList<>();
        int next;
        long config;
        boolean editing;
        Pending pending;
    }
    private static Session session(ServerPlayer player) { return sessions.computeIfAbsent(player.getUUID(),key -> new Session()); }
    private static boolean holding(ServerPlayer player) { return Surface.caller(player.getMainHandItem()) || Surface.caller(player.getOffhandItem()); }
    private static void notice(ServerPlayer player,String text) { player.displayClientMessage(Component.literal(text),true); }
    private static boolean require(ServerPlayer player,int stage) {
        if (OrbitalJurisdiction.stage(player.level())>=stage) return true;
        notice(player,NOTICE+stage);
        return false;
    }
    static void register(IEventBus mod,IEventBus game) {
        mod.addListener((RegisterPayloadHandlersEvent event) -> {
            var registry=event.registrar("2");
            registry.playToServer(Command.TYPE,StreamCodec.<FriendlyByteBuf,Command>of((buf,msg) -> {
                buf.writeUtf(msg.op,16); buf.writeUtf(msg.value,48); buf.writeInt(msg.index); buf.writeInt(msg.amount); buf.writeLong(msg.pos);
            },buf -> new Command(buf.readUtf(16),buf.readUtf(48),buf.readInt(),buf.readInt(),buf.readLong())),
                    (msg,ctx) -> handle((ServerPlayer)ctx.player(),msg));
            registry.playToClient(View.TYPE,StreamCodec.<FriendlyByteBuf,View>of((buf,msg) -> buf.writeNbt(msg.data),buf -> new View(buf.readNbt())),
                    (msg,ctx) -> display.accept(msg.data));
        });
        game.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (!Surface.caller(event.getItemStack())) return;
            if (event.getEntity() instanceof ServerPlayer player) open(player);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        });
        game.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (!Surface.caller(event.getItemStack())) return;
            if (event.getEntity() instanceof ServerPlayer player) {
                int armed=player.getPersistentData().getInt(TIER);
                if (player.isShiftKeyDown() && armed>0) strike(player,event.getPos(),armed-1);
                else open(player);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        });
        game.addListener((ServerTickEvent.Post event) -> {
            strikes.removeIf(IonStrike::step);
            for (var player : event.getServer().getPlayerList().getPlayers()) {
                var session=sessions.get(player.getUUID());
                if (session!=null && session.pending!=null && session.pending.tick(player)) session.pending=null;
            }
        });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) release(player);
        });
        game.addListener((ServerStoppingEvent event) -> {
            event.getServer().getPlayerList().getPlayers().forEach(Caller::release);
            strikes.clear(); sessions.clear();
        });
    }
    private static void release(ServerPlayer player) {
        var session=sessions.remove(player.getUUID());
        if (session!=null && session.pending!=null) session.pending.returnCargo(player);
    }
    static void config(ServerPlayer player,Station port) {
        var data=new CompoundTag();
        var session=session(player);
        session.editing=true;
        session.config=port.getBlockPos().asLong();
        data.putLong("pos",session.config);
        data.putString("edit",port.kind==Surface.Kind.WARP_BEACON ? "折跃信标名称" : "补给频道");
        data.putString("channel",port.label);
        PacketDistributor.sendToPlayer(player,new View(data));
    }
    private static String channel(ServerPlayer player) {
        var name=player.getPersistentData().getString(CHANNEL);
        return name.isBlank() ? "global" : name;
    }
    private static void open(ServerPlayer player) {
        var session=session(player);
        int now=player.serverLevel().getServer().getTickCount();
        if (now<session.next || !require(player,1)) return;
        if (session.pending!=null) { notice(player,"轨道任务进行中"); return; }
        session.next=now+5;
        session.editing=false;
        var data=new CompoundTag();
        var here=player.serverLevel();
        data.putInt("stage",OrbitalJurisdiction.stage(here));
        data.putLong("fe",ENGINE.state().capacitor());
        data.putString("channel",channel(player));
        session.rows=new Supply(player,channel(player)).catalog();
        session.targets.clear();
        var destinations=new ListTag();
        for (var entry : GlobalSupplyNetwork.get(here).entries()) {
            if (!entry.beacon() || !OrbitalJurisdiction.accessible(here,here.getServer().getLevel(entry.pos().dimension()))) continue;
            destinations.add(StringTag.valueOf(entry.name()+" / "+entry.pos().dimension().location().getPath()+" / "+entry.pos().pos().toShortString()));
            session.targets.add(new Destination(entry.pos(),null));
        }
        for (var other : here.getServer().getPlayerList().getPlayers()) {
            if (other==player || !friend(player,other) || !OrbitalJurisdiction.accessible(here,other.level())) continue;
            destinations.add(StringTag.valueOf("空降 / "+other.getScoreboardName()+" / "+other.level().dimension().location().getPath()));
            session.targets.add(new Destination(null,other.getUUID()));
        }
        data.put("targets",destinations);
        for (int start=0;start<Math.max(1,session.rows.size());start+=200) {
            var rows=new ListTag();
            for (int index=start;index<Math.min(start+200,session.rows.size());index++) {
                var row=session.rows.get(index);
                var tag=new CompoundTag();
                tag.putString("id",BuiltInRegistries.ITEM.getKey(row.key().getItem()).toString());
                String name=row.key().getHoverName().getString();
                tag.putString("name",name.substring(0,Math.min(96,name.length())));
                tag.putLong("stock",row.stock());
                tag.putBoolean("craft",row.craftable());
                rows.add(tag);
            }
            data.put("rows",rows);
            PacketDistributor.sendToPlayer(player,new View(data));
            data=new CompoundTag(); data.putBoolean("append",true);
        }
    }
    private static boolean friend(ServerPlayer player,ServerPlayer other) {
        return other.isAlive() && !other.isSpectator();
    }
    private static void handle(ServerPlayer player,Command msg) {
        var session=sessions.get(player.getUUID());
        if (session==null || !player.isAlive() || player.isSpectator()) return;
        var world=player.serverLevel();
        if (msg.op.equals("save")) {
            var pos=BlockPos.of(msg.pos);
            if (session.editing && session.config==msg.pos && player.canInteractWithBlock(pos,1) && world.mayInteract(player,pos)
                    && world.getBlockEntity(pos) instanceof Station station) station.configure(world,msg.value);
            session.editing=false;
            return;
        }
        if (session.editing || !holding(player) || !require(player,1)) return;
        if (session.pending!=null) { notice(player,"轨道任务进行中"); return; }
        int index=msg.index;
        switch(msg.op) {
            case "channel" -> {
                if (world.getServer().getTickCount()<session.next) return;
                player.getPersistentData().putString(CHANNEL,msg.value.strip());
                open(player);
            }
            case "supply" -> {
                if (index<0 || index>=session.rows.size() || msg.amount!=1 && msg.amount!=16 && msg.amount!=64) return;
                var row=session.rows.get(index);
                var network=new Supply(player,channel(player));
                var order=new Pending(player,"pod",player.blockPosition());
                if (row.craftable()) {
                    long available=network.catalog().stream().filter(item -> ItemStack.isSameItemSameComponents(item.key(),row.key()))
                            .mapToLong(Supply.Row::stock).findFirst().orElse(0);
                    if (available>=msg.amount) {
                        order.cargo=network.take(row.key(),msg.amount);
                        if (!order.cargo.isEmpty()) session.pending=order;
                        else notice(player,"库存不足");
                        return;
                    }
                    for (var store : network.stores.values()) {
                        order.job=store.craft(row.key(),msg.amount-(int)available);
                        if (order.job!=null) break;
                    }
                    if (order.job==null) { notice(player,"合成网络不可用"); return; }
                    order.request=row.key().copyWithCount(msg.amount);
                    notice(player,"自动合成已排队");
                } else {
                    order.cargo=network.take(row.key(),msg.amount);
                    if (order.cargo.isEmpty()) { notice(player,"库存不足"); return; }
                }
                session.pending=order;
            }
            case "recover" -> {
                if (index < -1 || index>=36) return;
                var network=new Supply(player,channel(player));
                int sent=0;
                for (int slot=0;slot<36;slot++) {
                    var stack=player.getInventory().getItem(slot);
                    if (stack.isEmpty() || Surface.caller(stack) || (index!=-1 ? index!=slot : !material(stack))) continue;
                    int accepted=stack.getCount()-network.put(stack.copy()).getCount();
                    stack.shrink(accepted);
                    sent+=accepted;
                }
                player.getInventory().setChanged();
                if (sent > 0) {
                    notice(player,"已回收上缴 "+sent+" 件物资至补给母仓");
                    session.pending=new Pending(player,"rocket",player.blockPosition().east());
                } else {
                    notice(player,"未检测到同频道「轨道量子补给母仓端口」或目标存储已满");
                }
            }
            case "strike" -> strike(player,player.blockPosition().below(),index);
            case "arm" -> {
                if (index>=0 && index<3 && require(player,2)) {
                    player.getPersistentData().putInt(TIER,index+1);
                    notice(player,"潜行右键地面锁定目标");
                }
            }
            case "warp" -> {
                if (index<0 || index>=session.targets.size()) return;
                var dest=session.targets.get(index);
                var order=new Pending(player,dest.friend==null ? "warp" : "drop",player.blockPosition());
                order.destination=dest;
                session.pending=order;
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(5,45,10));
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("通讯链路 // 轨道转运")));
            }
        }
    }
    private static boolean material(ItemStack stack) {
        return stack.getTags().anyMatch(tag -> Set.of("ores","raw_materials","ingots","stones","cobblestones","planks","logs","sand","gravels","storage_blocks","stone_bricks","bricks").contains(tag.location().getPath()))
                || stack.is(Items.DIRT) || stack.is(Items.DEEPSLATE) || stack.is(Items.NETHERRACK);
    }
    private static void strike(ServerPlayer player,BlockPos pos,int index) {
        if (index<0 || index>=3 || !require(player,2) || player.isSpectator() || !player.mayBuild() || session(player).pending!=null) return;
        var tier=IonStrike.TIERS.get(index);
        if (!ENGINE.state().draw(tier.cost())) { notice(player,"戴森电网储能不足"); return; }
        var order=new Pending(player,"strike",pos);
        order.tier=tier;
        session(player).pending=order;
        player.getPersistentData().remove(TIER);
    }
    private static BlockPos safe(ServerLevel world,BlockPos center,ServerPlayer player) {
        return safe(world,center,player,false);
    }
    private static BlockPos safe(ServerLevel world,BlockPos center,ServerPlayer player,boolean clearBeacon) {
        int range = clearBeacon ? 6 : 4;
        for (var pos : BlockPos.withinManhattan(center,range,4,range)) {
            if (pos.equals(center) || !world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)) continue;
            if (clearBeacon && Math.abs(pos.getX()-center.getX())<2 && Math.abs(pos.getZ()-center.getZ())<2) continue;
            var floor=world.getBlockState(pos.below());
            if (!floor.isFaceSturdy(world,pos.below(),Direction.UP) || floor.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                    || !pos.closerThan(center,range+2) || !world.getBlockState(pos).isAir() || !world.getBlockState(pos.above()).isAir()) continue;
            if (world.noCollision(player,player.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(player.position())))) return pos.immutable();
        }
        return null;
    }
    private static void land(ServerPlayer player,ServerLevel world,BlockPos pos,boolean clearBeacon) {
        var feet=safe(world,pos,player,clearBeacon);
        if (feet==null) { notice(player,"未找到安全落点"); return; }
        player.stopRiding();
        float yaw = player.getYRot();
        if (clearBeacon) {
            double dx = pos.getX() - feet.getX();
            double dz = pos.getZ() - feet.getZ();
            yaw = (float)(Math.toDegrees(Math.atan2(-dx, dz)));
        }
        player.teleportTo(world,feet.getX()+.5,feet.getY(),feet.getZ()+.5,yaw,0);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance=0;
        player.hurtMarked=true;
        if (clearBeacon) {
            effect(world,feet,"warp");
            world.playSound(null,feet,dev.modmind.unbound_mega.core.sound.MegaSounds.RIFT_TAP_PULSE.get(),SoundSource.PLAYERS,1.0f,1.25f);
        } else {
            impact(world,feet);
        }
    }
    private static void impact(ServerLevel world,BlockPos pos) {
        world.sendParticles(ParticleTypes.EXPLOSION,pos.getX()+.5,pos.getY()+.4,pos.getZ()+.5,4,.6,.1,.6,0);
        world.playSound(null,pos,SoundEvents.GENERIC_EXPLODE.value(),SoundSource.BLOCKS,2,.7f);
    }
    private static void effect(ServerLevel world,BlockPos pos,String effect) {
        var tag=new CompoundTag();
        tag.putString("fx",effect);
        tag.putLong("pos",pos.asLong());
        PacketDistributor.sendToPlayersNear(world,null,pos.getX(),pos.getY(),pos.getZ(),144,new View(tag));
    }
    private static final class Pending {
        final ServerLevel world;
        final String action;
        BlockPos pos;
        int time=60,wait;
        Destination destination;
        IonStrike.Tier tier;
        ItemStack cargo=ItemStack.EMPTY, request=ItemStack.EMPTY;
        Supply.Job job;
        Pending(ServerPlayer player,String action,BlockPos pos) {
            this.world=player.serverLevel(); this.action=action; this.pos=pos;
        }
        void returnCargo(ServerPlayer player) {
            while (!cargo.isEmpty()) {
                var part=cargo.split(cargo.getMaxStackSize());
                player.getInventory().placeItemBackInInventory(part);
            }
            if (tier!=null) ENGINE.state().charge(tier.cost());
        }
        boolean tick(ServerPlayer player) {
            if (world!=player.level() || !player.isAlive() || !require(player,tier==null ? 1 : 2)) { returnCargo(player); return true; }
            if (job!=null) {
                int result=job.poll();
                if (result==0 && ++wait<12000) return false;
                if (result!=1) { notice(player,"合成未完成，请检查网络"); return true; }
                cargo=new Supply(player,channel(player)).take(request,request.getCount());
                if (cargo.isEmpty()) { notice(player,"合成产物留在网络"); return true; }
                job=null;
            }
            var target=world;
            var anchor=pos;
            if (destination!=null) {
                if (destination.friend!=null) {
                    var other=world.getServer().getPlayerList().getPlayer(destination.friend);
                    if (other==null || !friend(player,other)) return true;
                    target=other.serverLevel(); anchor=other.blockPosition();
                } else {
                    target=world.getServer().getLevel(destination.beacon.dimension()); anchor=destination.beacon.pos();
                }
                if (!OrbitalJurisdiction.accessible(world,target)) { notice(player,NOTICE+2); return true; }
            }
            if (time==60) {
                if (action.equals("pod")) {
                    var landing=safe(world,player.blockPosition(),player);
                    if (landing!=null) pos=landing;
                }
                if (action.equals("drop")) effect(target,anchor,"pod");
                else effect(world,pos,action);
                if (action.equals("rocket") || action.equals("pod"))
                    world.playSound(null,pos,dev.modmind.unbound_mega.core.sound.MegaSounds.DROP_DISPATCH.get(),SoundSource.BLOCKS,1.1f,.95f);
                if (action.equals("warp") || action.equals("drop"))
                    world.playSound(null,pos,dev.modmind.unbound_mega.core.sound.MegaSounds.RIFT_TAP_PULSE.get(),SoundSource.PLAYERS,1.0f,.85f);
            }
            if (destination!=null && time==22) {
                String label = destination.beacon!=null && target.getBlockEntity(anchor) instanceof Station st ? st.label : "";
                dev.modmind.unbound_mega.core.travel.TravelNetwork.warp(player,world.dimension().location(),target.dimension().location(),label);
            }
            if (tier!=null && time%20==0) world.playSound(null,pos,SoundEvents.BEACON_ACTIVATE,SoundSource.BLOCKS,3,1.6f);
            if (--time>0) return false;
            if (tier!=null) {
                effect(world,pos,"beam"); impact(world,pos);
                strikes.add(new IonStrike(player,pos,tier));
            } else if (destination!=null) {
                boolean isBeacon = destination.beacon!=null;
                if (isBeacon) {
                    if (!(target.getBlockEntity(anchor) instanceof Station station) || station.kind!=Surface.Kind.WARP_BEACON) return true;
                    var group=world.getEntitiesOfClass(ServerPlayer.class,player.getBoundingBox().inflate(3),
                            other -> other!=player && player.distanceToSqr(other)<=9 && friend(player,other));
                    for (var other : group) land(other,target,anchor,true);
                }
                land(player,target,anchor,isBeacon);
            } else if (!cargo.isEmpty()) {
                impact(world,pos); returnCargo(player);
            }
            return true;
        }
    }
}
