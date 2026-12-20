package dev.modmind.unbound_mega.core.realm;

import com.mojang.serialization.MapCodec;
import dev.modmind.unbound_mega.ModMindEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RingworldZones {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "ringworld");
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, ID);
    public static final BlockPos SPAWN = new BlockPos(0, 65, 0);

    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, ModMindEntry.MOD_ID);

    static {
        GENERATORS.register("ringworld", () -> RingworldChunkGenerator.CODEC);
    }

    public static void register(IEventBus bus) {
        GENERATORS.register(bus);
    }

    private RingworldZones() {}
}
