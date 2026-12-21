package dev.modmind.pocketbosses;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public final class PlayerCodexData {
    public static final Codec<PlayerCodexData> CODEC = RecordCodecBuilder.create(b -> b.group(
        ResourceLocation.CODEC.listOf().optionalFieldOf("unlocked",List.of()).forGetter(d -> List.copyOf(d.unlockedBosses)),
        ResourceLocation.CODEC.listOf().optionalFieldOf("eggs",List.of()).forGetter(d -> List.copyOf(d.firstKillEggGranted)),
        Codec.unboundedMap(ResourceLocation.CODEC,Codec.INT).optionalFieldOf("kills",Map.of()).forGetter(d -> d.killCounts),
        ResourceLocation.CODEC.optionalFieldOf("primary").forGetter(d -> Optional.ofNullable(d.preferredPrimaryBoss)),
        UUIDUtil.CODEC.optionalFieldOf("pet").forGetter(d -> Optional.ofNullable(d.preferredPet)),
        Codec.BOOL.optionalFieldOf("cosmetic",false).forGetter(d -> d.cosmeticsOnly)
    ).apply(b,PlayerCodexData::new));

    public final Set<ResourceLocation> unlockedBosses = new HashSet<>(), firstKillEggGranted = new HashSet<>();
    public final Map<ResourceLocation,Integer> killCounts = new HashMap<>();
    public ResourceLocation preferredPrimaryBoss;
    public UUID preferredPet;
    public boolean cosmeticsOnly;
    public PlayerCodexData() {}
    private PlayerCodexData(List<ResourceLocation> unlocked,List<ResourceLocation> eggs,Map<ResourceLocation,Integer> kills,
                            Optional<ResourceLocation> primary,Optional<UUID> pet,boolean cosmetic) {
        unlockedBosses.addAll(unlocked);
        firstKillEggGranted.addAll(eggs);
        killCounts.putAll(kills);
        preferredPrimaryBoss = primary.orElse(null);
        preferredPet = pet.orElse(null);
        cosmeticsOnly = cosmetic;
    }
    public static PlayerCodexData of(Player player) { return player.getData(ModMindEntry.CODEX.get()); }
    public void select(PocketBossEntity pet) {
        preferredPrimaryBoss = pet.bossId();
        preferredPet = pet.getUUID();
    }
    public boolean reward(ResourceLocation id,double roll,double chance) {
        unlockedBosses.add(id);
        killCounts.merge(id,1,Integer::sum);
        return firstKillEggGranted.add(id) || roll < chance;
    }
}
