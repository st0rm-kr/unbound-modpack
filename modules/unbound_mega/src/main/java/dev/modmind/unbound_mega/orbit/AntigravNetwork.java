package dev.modmind.unbound_mega.orbit;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class AntigravNetwork {
    private static final ResourceLocation FIELD = ResourceLocation.parse("unbound_mega:flight_field");
    private static final String TIMER = "unbound_mega:grace";
    public static int remaining(boolean covered,int previous) { return covered ? 61 : Math.max(0,previous-1); }
    public static boolean stop(boolean owned,boolean independent) { return owned && !independent; }
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var attr = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (attr == null) return;
        boolean owned = attr.hasModifier(FIELD);
        boolean covered = Station.covers(player.serverLevel(),player.position(),Surface.Kind.ANTIGRAV_PYLON);
        var data = player.getPersistentData();
        int left = remaining(covered,data.getInt(TIMER));
        if (left > 0) {
            data.putInt(TIMER,left);
            if (!owned) attr.addTransientModifier(new AttributeModifier(FIELD,1,AttributeModifier.Operation.ADD_VALUE));
            player.fallDistance = 0;
            if (!covered && left==60) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,260));
            if (!covered && left % 2 == 0) player.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT,
                    "即将离开反重力场 %.1f 秒",left/20.0)),true);
        } else if (owned) {
            data.remove(TIMER);
            attr.removeModifier(FIELD);
            if (stop(owned,player.mayFly() || player.isCreative() || player.isSpectator())) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,200));
            }
        }
    }
}
