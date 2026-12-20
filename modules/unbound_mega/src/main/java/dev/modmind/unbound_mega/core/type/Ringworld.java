package dev.modmind.unbound_mega.core.type;

import net.minecraft.resources.ResourceLocation;

public final class Ringworld implements MegastructureType {
    public static final ResourceLocation ID = ResourceLocation.parse("unbound_mega:ringworld");

    @Override
    public boolean hasElevator(int stage) {
        return false;
    }
}
