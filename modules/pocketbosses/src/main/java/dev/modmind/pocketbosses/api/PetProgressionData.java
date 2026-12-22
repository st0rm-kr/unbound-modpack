package dev.modmind.pocketbosses.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Immutable so an ItemStack's component hash never changes under the stack. */
public record PetProgressionData(int level, int experience, int bondLevel, int affection,
                                 Set<ResourceLocation> unlockedSkills, int combatKills, long totalDamageDealt) {
    public static final int MAX_LEVEL = 50;
    public static final PetProgressionData NEW = new PetProgressionData(1,0,1,0,Set.of(),0,0);
    public static final Codec<PetProgressionData> CODEC = RecordCodecBuilder.create(b -> b.group(
        Codec.intRange(1,MAX_LEVEL).optionalFieldOf("level",1).forGetter(PetProgressionData::level),
        Codec.INT.optionalFieldOf("xp",0).forGetter(PetProgressionData::experience),
        Codec.INT.optionalFieldOf("bond",1).forGetter(PetProgressionData::bondLevel),
        Codec.intRange(0,100).optionalFieldOf("affection",0).forGetter(PetProgressionData::affection),
        ResourceLocation.CODEC.listOf().xmap(Set::copyOf,List::copyOf).optionalFieldOf("skills",Set.of()).forGetter(PetProgressionData::unlockedSkills),
        Codec.INT.optionalFieldOf("kills",0).forGetter(PetProgressionData::combatKills),
        Codec.LONG.optionalFieldOf("damage",0L).forGetter(PetProgressionData::totalDamageDealt)
    ).apply(b,PetProgressionData::new));

    public PetProgressionData {
        unlockedSkills = Set.copyOf(unlockedSkills);
        if (level < 1 || level > MAX_LEVEL || experience < 0 || bondLevel < 1 || affection < 0 ||
            affection > 100 || combatKills < 0 || totalDamageDealt < 0) throw new IllegalArgumentException("Invalid progression");
    }
    public int xpRequiredForNextLevel() { return level == MAX_LEVEL ? 0 : 50 * level; }
    public PetProgressionData addExperience(int amount) {
        long xp = (long)experience + Math.max(0, amount);
        int l = level;
        while (l < MAX_LEVEL && xp >= l * 50) xp -= l++ * 50;
        return new PetProgressionData(l,l == MAX_LEVEL ? 0 : (int)xp,bondLevel,affection,unlockedSkills,combatKills,totalDamageDealt);
    }
    public PetProgressionData addAffection(int amount) {
        return new PetProgressionData(level,experience,bondLevel,(int)Math.clamp((long)affection+amount,0L,100L),unlockedSkills,combatKills,totalDamageDealt);
    }
    public PetProgressionData unlockSkill(ResourceLocation id) {
        if (unlockedSkills.contains(id)) return this;
        var ids = new HashSet<>(unlockedSkills);
        ids.add(id);
        return new PetProgressionData(level,experience,bondLevel,affection,ids,combatKills,totalDamageDealt);
    }
    public PetProgressionData recordHit(float damage, boolean killed) {
        return new PetProgressionData(level,experience,bondLevel,affection,unlockedSkills,combatKills+(killed?1:0),
            totalDamageDealt+Math.max(0,Math.round(damage)));
    }
}
