package dev.modmind.unbound_mega.machine;

import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;

// Last twenty completed server ticks, shared across dimensions.
public final class Throughput {
    private static final WeakHashMap<MinecraftServer, Throughput> meters = new WeakHashMap<>();
    private final long[] ticks = new long[21], ore = new long[21], energy = new long[21];

    private final java.util.Map<net.minecraft.resources.ResourceLocation,Throughput> stations=new java.util.HashMap<>();

    static void mined(ServerLevel world,net.minecraft.resources.ResourceLocation station,int count) {
        if(count<=0) return;
        add(world,count,0);
        meters.get(world.getServer()).stations.computeIfAbsent(station,k->new Throughput())
                .recordTick(world.getServer().getTickCount(),count,0);
    }

    public static int rate(MinecraftServer server,net.minecraft.resources.ResourceLocation station) {
        var global=meters.get(server);
        var local=global==null?null:global.stations.get(station);
        if(local==null) return 0;
        long sum=0;
        for(int i=0;i<21;i++) {
            long age=server.getTickCount()-local.ticks[i];
            if(age>=1 && age<=20) sum+=local.ore[i];
        }
        return (int)Math.min(Integer.MAX_VALUE,sum);
    }

    static void add(ServerLevel world, int items, int fe) {
        if (items == 0 && fe == 0) return;
        var server = world.getServer();
        var meter = meters.computeIfAbsent(server, ignored -> new Throughput());
        meter.recordTick(server.getTickCount(),items,fe);
    }

    private void recordTick(int now,int items,int fe) {
        int i = Math.floorMod(now,21);
        if (ticks[i] != now) {
            ticks[i] = now;
            ore[i] = energy[i] = 0;
        }
        ore[i] += items;
        energy[i] += fe;
    }

    static void snapshot(MinecraftServer server, CompoundTag data) {
        var meter = meters.get(server);
        if (meter == null) return;
        long items = 0, fe = 0;
        for (int i=0; i<21; i++) {
            long age = server.getTickCount()-meter.ticks[i];
            if (age < 1 || age > 20) continue;
            items += meter.ore[i];
            fe += meter.energy[i];
        }
        data.putLong("oreRate",items);
        data.putLong("gridLoad",fe/20);
    }
}
