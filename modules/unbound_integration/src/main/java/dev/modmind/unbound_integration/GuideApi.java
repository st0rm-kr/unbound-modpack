package dev.modmind.unbound_integration;

import net.minecraft.server.MinecraftServer;
import java.util.UUID;

/** 仅服务线程。权限只代表已发给该玩家的个人开拓奖励。 */
public final class GuideApi {
    private GuideApi() {}

    public static boolean hasPermission(MinecraftServer server, UUID actor, String permission) {
        if (server == null || actor == null || !server.isSameThread()) return false;
        try {
            return GuideServer.get(server).permission(actor,permission);
        } catch (IllegalStateException unavailable) {
            return false;
        }
    }
}
