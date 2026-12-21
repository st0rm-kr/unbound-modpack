package dev.modmind.pocketbosses;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import dev.modmind.pocketbosses.api.*;

public record BossDefinition(String sourceModId, ResourceLocation entityId, Signature signature,
                             BossBaseStats stats, List<SkillUnlockSpec> skills) {
    public static final Codec<BossDefinition> CODEC = RecordCodecBuilder.create(b -> b.group(
        Codec.STRING.fieldOf("sourceModId").forGetter(BossDefinition::sourceModId),
        ResourceLocation.CODEC.fieldOf("entityId").forGetter(BossDefinition::entityId),
        Codec.STRING.optionalFieldOf("signature","").forGetter(d -> d.signature.key()),
        Codec.doubleRange(1,1024).optionalFieldOf("health",28d).forGetter(d -> d.stats.maxHp()),
        Codec.doubleRange(0,2048).optionalFieldOf("attack",4d).forGetter(d -> d.stats.attack()),
        Codec.doubleRange(0,30).optionalFieldOf("armor",3d).forGetter(d -> d.stats.armor()),
        Codec.doubleRange(0.01,1).optionalFieldOf("speed",0.32).forGetter(d -> d.stats.moveSpeed()),
        Codec.intRange(0,72000).optionalFieldOf("cooldown",0).forGetter(d -> d.stats.ultimateCooldown())
    ).apply(b,BossDefinition::create));

    public BossDefinition { skills = List.copyOf(skills); }
    public static BossDefinition create(String mod, ResourceLocation id, String style, double hp,
                                         double attack, double armor, double speed, int cd) {
        Signature s = style.isBlank()?Arrays.stream(Signature.values()).filter(k -> k.entity.equals(id))
            .findFirst().orElseGet(() -> Signature.infer(id)):Signature.valueOf(style.toUpperCase(Locale.ROOT));
        return new BossDefinition(mod,id,s,new BossBaseStats(hp,attack,armor,speed,cd==0?s.cooldown:cd),
            List.of(new SkillUnlockSpec(ModMindEntry.id(s.key()+"/passive"),PetSkillSlot.PASSIVE,1),
                    new SkillUnlockSpec(ModMindEntry.id(s.key()+"/ultimate"),PetSkillSlot.ULTIMATE_PRIMARY,1)));
    }
    public Component name() {
        return entityId.equals(signature.entity) ? signature.label("boss") : Component.translatableWithFallback(
            "entity."+entityId.toLanguageKey(),entityId.toString());
    }
}
