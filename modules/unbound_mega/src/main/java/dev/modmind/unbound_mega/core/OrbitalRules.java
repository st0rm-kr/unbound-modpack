package dev.modmind.unbound_mega.core;

import net.minecraft.resources.ResourceLocation;

public final class OrbitalRules {
    private OrbitalRules() {}
    public static final int ASCENT_COST = 50_000;

    public static boolean localStation(ResourceLocation dimension, ResourceLocation host, int stage) {
        return stage > 0 && dimension.equals(host);
    }

    public static boolean dropEligible(String type) {
        return !type.equals("mantle_drill") && !type.equals("wormhole_tap");
    }

    public static boolean canLaunch(boolean creative, int energy) {
        return creative || energy >= ASCENT_COST;
    }

    public static float ringRadius(float radius, int layer) {
        float limb = radius / (float)Math.sqrt(1 - radius * radius / 576f);
        return limb * (1.18f + layer * .11f);
    }

    public static int deliver(boolean orbital, dev.modmind.unbound_mega.core.type.DysonRing.Reading grid,
                              net.neoforged.neoforge.energy.IEnergyStorage sink) {
        return orbital && grid.stage() >= 1 && grid.power() > 0 ? sink.receiveEnergy(grid.power(),false) : 0;
    }
}
