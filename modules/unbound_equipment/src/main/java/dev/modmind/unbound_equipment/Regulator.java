package dev.modmind.unbound_equipment;

import me.moltea.unbound.rocket.Worlds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import java.util.WeakHashMap;

public final class Regulator {
    public static final String ID="atmosphere_regulator";
    public static final int COST=10, COOLDOWN=60;
    private static final WeakHashMap<ServerPlayer,Long> lastRequest=new WeakHashMap<>();

    public enum Action {
        CLEAR(-1), RAIN(-1), THUNDER(-1), DAWN(0), NOON(6000), DUSK(12000), MIDNIGHT(18000);
        final int phase;
        Action(int phase){this.phase=phase;}
        public boolean weather(){return phase<0;}
        boolean rain(){return this==RAIN || this==THUNDER;}
        boolean thunder(){return this==THUNDER;}
        long time(long now){return weather()?now:now-Math.floorMod(now,24000)+phase;}
        public String key(){return "ue.regulator."+name().toLowerCase(java.util.Locale.ROOT);}
        static Action decode(int code){return code>=0 && code<values().length?values()[code]:null;}
        boolean allowed(boolean atmosphere, int energy, boolean cooling){
            return (!weather() || atmosphere) && (energy>=COST || !cooling);
        }
    }

    public static boolean atmosphere(Level level){
        return level.dimension()==Level.OVERWORLD || (level.dimensionType().hasSkyLight()
            && !level.dimensionType().hasCeiling() && level.dimension()!=Level.END
            && Worlds.vanillaWeather(level.dimension()));
    }

    static void apply(ServerPlayer player, Network.Adjust request){
        var action=Action.decode(request.action());
        if(action==null || !player.isAlive() || player.isSpectator()) return;
        var stack=player.getItemInHand(request.offhand()?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
        if(!stack.is(ModMindEntry.item(ID))) return;
        var level=player.serverLevel();
        long tick=level.getGameTime();
        if(lastRequest.getOrDefault(player,Long.MIN_VALUE)==tick) return;
        lastRequest.put(player,tick);
        var power=Power.of(stack);
        var cooldowns=player.getCooldowns();
        boolean air=atmosphere(level);
        if(!action.allowed(air,power.getEnergyStored(),cooldowns.isOnCooldown(stack.getItem()))){
            if(action.weather() && !air) player.displayClientMessage(Component.translatable("ue.regulator.vacuum"),true);
            return;
        }
        // Vanilla derived level data delegates the clock and weather to the overworld.
        var world=level.getServer().overworld();
        if(action.weather()){
            world.setWeatherParameters(action.rain()?0:12000,action.rain()?12000:0,action.rain(),action.thunder());
            if(level!=world) level.setWeatherParameters(action.rain()?0:12000,action.rain()?12000:0,action.rain(),action.thunder());
        } else {
            long target=action.time(world.getDayTime());
            world.setDayTime(target);
            if(level!=world) level.setDayTime(target);
        }
        if(!power.spend(COST)) cooldowns.addCooldown(stack.getItem(),COOLDOWN);
        player.displayClientMessage(Component.translatable("ue.regulator.applied",Component.translatable(action.key())),true);
    }
}
