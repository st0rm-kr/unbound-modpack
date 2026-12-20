package dev.modmind.unbound_mega.compat.unbound;

import dev.modmind.unbound_mega.core.travel.TravelNetwork;
import me.moltea.unbound.space.SpaceMap;
import net.minecraft.server.level.ServerPlayer;

public final class UnboundNativeServer {
    public static boolean knows(ServerPlayer player, SpaceMap.Body target) {
        if (player == null || target == null || !target.id().startsWith("mark:mega:")) return false;
        return TravelNetwork.knowsStation(player, target.center());
    }
}
