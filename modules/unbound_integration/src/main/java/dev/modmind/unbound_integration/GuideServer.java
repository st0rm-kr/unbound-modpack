package dev.modmind.unbound_integration;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.util.*;
import static dev.modmind.unbound_integration.GuideModel.*;
import static dev.modmind.unbound_integration.GuideNetwork.*;
import static dev.modmind.unbound_integration.GuideRewards.Result;

/** 一服一实例。外部事件、指令及 NeoForge 默认 MAIN 载荷都在服务线程汇合。 */
final class GuideServer {
    private static final Logger LOG = LogUtils.getLogger();
    private final MinecraftServer server;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private GuideData data;
    private GuideBook book;
    private Map<Goal, Item> statistics = Map.of();
    private boolean reloadError;

    static final class Session {
        Snapshot sent;
        UUID token = UUID.randomUUID();
        boolean busy, warned, dirty = true;
        int credits = 4;
        int last;
        void reset() {
            token = UUID.randomUUID();
            dirty = true;
        }
        boolean admit(int tick) {
            if (busy) return false;
            if (tick - last >= 5) {
                credits = Math.min(4,credits + (tick-last)/5);
                last = tick;
            }
            if (credits == 0) return false;
            credits--;
            return true;
        }
    }

    private static final Map<MinecraftServer, GuideServer> SERVERS = new IdentityHashMap<>();

    static GuideServer get(MinecraftServer server) {
        GuideServer guide = SERVERS.get(server);
        if (guide == null) throw new IllegalStateException("日志尚未启动");
        return guide;
    }

    private GuideServer(MinecraftServer server) {
        this.server = server;
    }

    void start() {
        try {
            GuideData loaded = server.overworld().getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(GuideData::new, GuideData::load, null), GuideData.NAME);
            loaded.check();
            data = loaded;
            reload();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) login(p);
        } catch (RuntimeException | LinkageError bad) {
            LOG.error("[Journal] 无法载入开拓记录，暂停开拓功能",bad);
        }
    }

    private void reload() {
        try {
            var candidate = PackJournal.catalog();
            Map<Goal,Item> selected = new HashMap<>();
            for (Node node : candidate.nodes()) {
                for (var goals : List.of(node.goals(),node.reveal())) for (Goal goal : goals) {
                    if (goal.type().equals("use") || goal.type().equals("craft"))
                        selected.put(goal,BuiltInRegistries.ITEM.get(ResourceLocation.parse(goal.id())));
                }
            }
            statistics = Map.copyOf(selected);
            book = candidate;
            reloadError = false;
            sessions.values().forEach(Session::reset);
            LOG.info("[Journal] 开拓 v{}，{} 节点", book.version(),book.nodes().size());
        } catch (RuntimeException | LinkageError bad) {
            reloadError = true;
            LOG.error("[Journal] 日志加载失败，保留上次有效版本",bad);
        }
    }

    static void register(IEventBus game) {
        game.addListener(EventPriority.LOWEST, (ServerStartedEvent e) -> {
            var guide = new GuideServer(e.getServer());
            SERVERS.put(e.getServer(), guide);
            guide.start();
        });
        game.addListener((ServerStoppedEvent e) -> SERVERS.remove(e.getServer()));
        game.addListener((ServerTickEvent.Post e) -> {
            var guide = SERVERS.get(e.getServer());
            if (guide != null) guide.tick();
        });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && SERVERS.containsKey(p.server))
                get(p.server).logout(p.getUUID());
        });
        game.addListener((OnDatapackSyncEvent e) -> {
            if (e.getPlayer() == null) get(e.getPlayerList().getServer()).reload();
        });
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !p.isFakePlayer()) {
                StarterJournal.grant(p);
                get(p.server).login(p);
            }
        });
        game.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) note(p,"dimension",e.getTo().location().toString(),1);
        });
        game.addListener((AdvancementEvent.AdvancementEarnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) note(p,"advancement",e.getAdvancement().id().toString(),1);
        });
        game.addListener((LivingEntityUseItemEvent.Finish event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                    || player.isFakePlayer() || !player.server.isSameThread() || event.getItem().isEmpty()) return;
            String dish = item(event.getItem());
            if (!GuideData.lunarDish(dish)) return;
            var guide = get(player.server);
            if (guide.data != null && guide.online(player) && guide.sessions.containsKey(player.getUUID()))
                guide.data.finishedMeal(player.getUUID(),player.level().dimension().location().toString(),dish);
        });
        game.addListener((PlayerEvent.ItemCraftedEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !e.getCrafting().isEmpty()) {
                String id = item(e.getCrafting());
                note(p,"craft",id,e.getCrafting().getCount());
                note(p,"item",id,e.getCrafting().getCount());
            }
        });
    }

    private static String item(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }

    static void note(ServerPlayer p, String type, String id, long count) {
        if (!p.server.isSameThread() || p.isFakePlayer() || p.server.getPlayerList().getPlayer(p.getUUID()) != p) return;
        var guide = get(p.server);
        if (guide.data != null && guide.sessions.containsKey(p.getUUID()))
            guide.data.observe(p.getUUID(),type,id,count);
    }

    private void login(ServerPlayer player) {
        if (data == null || player.isFakePlayer()) return;
        UUID actor = player.getUUID();
        sessions.remove(actor);
        try {
            GuideRewards.login(player,data);
            sessions.put(actor,new Session());
            observe(player);
        } catch (RuntimeException | LinkageError bad) {
            sessions.remove(actor);
            LOG.error("[Journal] 暂停玩家 {} 的开拓同步及领奖",actor,bad);
        }
    }

    void logout(UUID actor) { sessions.remove(actor); }

    private void observe(ServerPlayer player) {
        UUID actor = player.getUUID();
        data.observe(actor,"dimension",player.level().dimension().location().toString(),1);
        var inventory = player.getInventory();
        Map<String,Long> held = new HashMap<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty()) held.merge(item(stack),(long)stack.getCount(),Long::sum);
        }
        held.forEach((key,count) -> data.observe(actor,"item",key,count));
        if (book == null) return;
        statistics.forEach((goal,target) -> {
            var kind = goal.type().equals("use") ? Stats.ITEM_USED : Stats.ITEM_CRAFTED;
            data.restoreStat(actor,goal.type(),goal.id(),player.getStats().getValue(kind,target));
        });
        for (String key : book.advancements()) {
            var advancement = server.getAdvancements().get(ResourceLocation.parse(key));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone())
                data.observe(actor,"advancement",key,1);
        }
    }

    private boolean online(ServerPlayer p) {
        return server.isSameThread() && server.getPlayerList().getPlayer(p.getUUID()) == p && !p.isFakePlayer()
                && p.connection != null && p.connection.isAcceptingMessages();
    }

    private Snapshot evaluate(UUID actor, UUID token) {
        if (book == null || data == null) throw new IllegalStateException("日志未就绪");
        return new GuideProgress(data, actor).evaluate(book,token);
    }

    Snapshot inspect(UUID target) { return evaluate(target,new UUID(0,0)); }

    boolean permission(UUID actor, String id) {
        if (!server.isSameThread() || data == null || !GuideBook.permission(id)) return false;
        if (server.getPlayerList().getPlayer(actor) != null && !sessions.containsKey(actor)) return false;
        var p = data.find(actor);
        return p != null && p.wallet.permissions().contains(id);
    }

    private Snapshot update(ServerPlayer p, Session session) {
        if (book == null || data == null || !online(p)) throw new IllegalStateException("日志未就绪");
        observe(p);
        return evaluate(p.getUUID(),session.token);
    }

    private void sync(ServerPlayer player, Session session, Snapshot view) {
        if (!view.equals(session.sent)) {
            GuideNetwork.send(player,view);
            session.sent = view;
        }
        session.warned = false;
        session.dirty = false;
    }

    void tick() {
        if (data == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Session session = sessions.get(p.getUUID());
            if (session == null) continue;
            if (!online(p)) continue;
            if (book == null || !session.dirty && server.getTickCount() % 20 != 0) continue;
            try {
                sync(p,session,update(p,session));
            } catch (RuntimeException | LinkageError failure) {
                session.dirty = false;
                if (!session.warned) LOG.warn("[Journal] 开拓同步暂停 {}",p.getUUID(),failure);
                session.warned = true;
            }
        }
    }

    Snapshot status(ServerPlayer p) {
        Session session = sessions.get(p.getUUID());
        if (session == null || !session.admit(server.getTickCount())) throw new IllegalStateException("会话不可用或操作过快");
        var view = update(p,session);
        sync(p,session,view);
        return view;
    }

    String diagnostics() {
        return (reloadError ? "上次重载失败，" : "") + "奖励由个人背包结算";
    }

    void action(ServerPlayer player, Request request) {
        try {
            Result result = operate(player,request,request.node());
            if (result != Result.BUSY && (result != Result.SUCCESS || request.op() == Op.CLAIM))
                player.sendSystemMessage(Component.literal("开拓 · " + result.message));
        } catch (RuntimeException | LinkageError bad) {
            LOG.warn("[Journal] 拒绝开拓操作 {}",player.getUUID(),bad);
        }
    }

    /** 命令没有远程快照参数，服务端直接以当前视图创建操作。客户端只能提供版本、令牌及节点。 */
    Result operate(ServerPlayer p, Request request, String node) {
        if (!online(p) || !p.isAlive() || p.isSpectator()) return Result.STALE;
        UUID actor = p.getUUID();
        Session s = sessions.get(actor);
        if (s == null || book == null) return Result.STALE;
        if (!s.admit(server.getTickCount())) return Result.BUSY;
        s.busy = true;
        try {
            Snapshot view = update(p,s);
            if (request != null && !request.matches(view)) {
                sync(p,s,view);
                return Result.STALE;
            }
            var person = data.player(actor);
            var progress = view.find(node);
            Result result = Result.SUCCESS;
            switch (request == null ? Op.CLAIM : request.op()) {
                case REFRESH -> { }
                case OPEN -> {
                    if (!person.opened) {
                        person.opened = true;
                        data.setDirty();
                    }
                }
                case TRACK -> {
                    if (!node.isEmpty() && (progress == null || progress.status() == Status.HIDDEN)) return Result.LOCKED;
                    person.tracked = node;
                    data.setDirty();
                }
                case CLAIM -> result = GuideRewards.claim(p,progress,data,
                        () -> online(p) && p.isAlive() && !p.isSpectator() && sessions.get(actor) == s
                                && view.token().equals(s.token));
            }
            if (online(p) && sessions.get(actor) == s) {
                sync(p,s,evaluate(actor,s.token));
            }
            return result;
        } finally {
            s.busy = false;
        }
    }
}
