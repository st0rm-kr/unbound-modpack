package dev.modmind.unbound_mega_api.registry;

/** A reusable callback composed by a type. The engine owns scheduling. */
@FunctionalInterface
public interface MegaBehavior {
    void tick(MegaContext ctx);
}
