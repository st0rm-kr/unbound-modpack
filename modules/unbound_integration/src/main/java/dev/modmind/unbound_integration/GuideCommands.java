package dev.modmind.unbound_integration;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import static net.minecraft.commands.Commands.*;
import static dev.modmind.unbound_integration.GuideModel.*;

final class GuideCommands {
    static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return literal("guide")
                .executes(c -> run(c.getSource(),"summary",null,null))
                .then(literal("status").then(argument("node",StringArgumentType.word())
                        .executes(c -> run(c.getSource(),"status",StringArgumentType.getString(c,"node"),null))))
                .then(literal("permission").then(argument("key",StringArgumentType.greedyString())
                        .executes(c -> run(c.getSource(),"permission",StringArgumentType.getString(c,"key"),null))))
                .then(literal("claim").then(argument("node",StringArgumentType.word())
                        .executes(c -> run(c.getSource(),"claim",StringArgumentType.getString(c,"node"),null))))
                .then(literal("inspect").requires(s -> s.hasPermission(2))
                        .then(argument("uuid",UuidArgument.uuid()).then(argument("node",StringArgumentType.word())
                                .executes(c -> run(c.getSource(),"inspect",StringArgumentType.getString(c,"node"),
                                        UuidArgument.getUuid(c,"uuid"))))));
    }

    private static int run(CommandSourceStack source, String op, String key, UUID target) {
        try {
            var guide = GuideServer.get(source.getServer());
            if (target != null) {
                if (!source.hasPermission(2) || !op.equals("inspect")) return 0;
                return describe(source, guide.inspect(target),key);
            }
            if (!(source.getEntity() instanceof ServerPlayer player) || source.source != player)
                return fail(source,"请由玩家本人执行。管理员可用 guide inspect <UUID> <节点ID> 只读检查。");
            if (op.equals("permission")) {
                if (!GuideBook.permission(key)) return fail(source,"权限 ID 无效");
                return ok(source,key + " " + (guide.permission(player.getUUID(),key) ? "已授权" : "未授权"));
            }
            if (op.equals("claim")) {
                if (!GuideBook.stable(key)) return fail(source,"节点 ID 无效");
                var result = guide.operate(player,null,key);
                return result == GuideRewards.Result.SUCCESS ? ok(source,key + " 已领取") : fail(source,result.message);
            }
            var view = guide.status(player);
            if (key != null) return describe(source,view,key);
            var ready = view.nodes().stream().filter(n -> n.status() == Status.READY).map(p -> p.node().id()).toList();
            return ok(source,"开拓 v" + view.version() + "，达成 "
                    + view.nodes().stream().filter(Progress::achieved).count() + "/" + view.nodes().size()
                    + "，待领 " + ready.size() + " " + ready.stream().limit(8).toList() + "。" + guide.diagnostics());
        } catch (RuntimeException | LinkageError failure) {
            LogUtils.getLogger().debug("[Journal] 查询或操作不可用",failure);
            return fail(source,"未登记、开拓服务不可用或操作过快，请检查 [Journal] 日志。");
        }
    }

    private static int describe(CommandSourceStack source, Snapshot view, String key) {
        var p = view.find(key);
        if (p == null || p.status() == Status.HIDDEN) return fail(source,"节点未知或未发现");
        StringBuilder out = new StringBuilder().append(view.player())
                .append(" v").append(view.version()).append(" ").append(key).append(" ").append(p.status())
                .append(" 本人已领=").append(p.claimed());
        for (int i = 0; i < p.counts().size(); i++) {
            var goal = p.node().goals().get(i);
            out.append("\n").append(goal.type()).append(" ").append(goal.id());
            if (goal.subject() != null) out.append(" [").append(goal.subject()).append("]");
            out.append(" ").append(p.counts().get(i)).append("/").append(goal.count());
        }
        return ok(source,out.toString());
    }

    private static int fail(CommandSourceStack source, String text) {
        source.sendFailure(Component.literal(text));
        return 0;
    }

    private static int ok(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text),false);
        return 1;
    }
}
