package dev.modmind.unbound_mega.core.type;

public final class OrbitalHub implements MegastructureType {
    @Override public boolean hasElevator(int stage) { return stage >= 1; }
}
