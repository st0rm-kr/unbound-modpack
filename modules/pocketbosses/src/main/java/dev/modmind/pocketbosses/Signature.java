package dev.modmind.pocketbosses;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.*;
import net.minecraft.world.effect.*;
import net.minecraft.core.Holder;
import dev.modmind.pocketbosses.api.*;

/** One visual rig and combat profile per curated boss. */
public enum Signature {
    ENDER_DRAGON("minecraft:ender_dragon",true,0xc957ff,MobEffects.SLOW_FALLING,Pattern.CONE,Impact.HARM,ParticleTypes.DRAGON_BREATH,"ender_dragon.growl",400),
    WITHER("minecraft:wither",true,0xccf5ff,MobEffects.DAMAGE_BOOST,Pattern.VOLLEY,Impact.WITHER,ParticleTypes.SMOKE,"wither.shoot",440),
    WARDEN("minecraft:warden",false,0x24ffe4,MobEffects.DAMAGE_RESISTANCE,Pattern.BEAM,Impact.DEAF,ParticleTypes.SONIC_BOOM,"warden.sonic_boom",480),
    ELDER_GUARDIAN("minecraft:elder_guardian",true,0xff934a,MobEffects.WATER_BREATHING,Pattern.BEAM,Impact.FATIGUE,ParticleTypes.BUBBLE_POP,"elder_guardian.curse",520),
    IGNIS("cataclysm:ignis",true,0xfff274,MobEffects.FIRE_RESISTANCE,Pattern.ARC,Impact.BURN,ParticleTypes.FLAME,"blaze.shoot",560),
    NETHERITE_MONSTROSITY("cataclysm:netherite_monstrosity",false,0xff681e,MobEffects.DAMAGE_RESISTANCE,Pattern.RING,Impact.BURN,ParticleTypes.LAVA,"ravager.roar",600),
    ENDER_GUARDIAN("cataclysm:ender_guardian",false,0xff69ff,MobEffects.ABSORPTION,Pattern.PULL,Impact.LIFT,ParticleTypes.REVERSE_PORTAL,"enderman.teleport",400),
    THE_HARBINGER("cataclysm:the_harbinger",true,0xff2925,MobEffects.NIGHT_VISION,Pattern.BEAM,Impact.BURN,ParticleTypes.ELECTRIC_SPARK,"guardian.attack",440),
    THE_LEVIATHAN("cataclysm:the_leviathan",true,0xe881ff,MobEffects.DOLPHINS_GRACE,Pattern.PULL,Impact.SLOW,ParticleTypes.NAUTILUS,"dolphin.splash",480),
    ANCIENT_REMNANT("cataclysm:ancient_remnant",false,0x25ffd4,MobEffects.MOVEMENT_SPEED,Pattern.WAVE,Impact.WEAK,ParticleTypes.CLOUD,"camel.dash",520),
    MALEDICTUS("cataclysm:maledictus",false,0x32ffdb,MobEffects.DAMAGE_BOOST,Pattern.ARC,Impact.WITHER,ParticleTypes.SOUL,"vex.charge",560),
    SCYLLA("cataclysm:scylla",true,0x61faff,MobEffects.CONDUIT_POWER,Pattern.STORM,Impact.SHOCK,ParticleTypes.ELECTRIC_SPARK,"lightning_bolt.thunder",600),
    NIGHT_LICH("bosses_of_mass_destruction:lich",true,0x68daff,MobEffects.NIGHT_VISION,Pattern.VOLLEY,Impact.SLOW,ParticleTypes.END_ROD,"evoker.cast_spell",400),
    GAUNTLET("bosses_of_mass_destruction:gauntlet",true,0xff7a22,MobEffects.DIG_SPEED,Pattern.METEOR,Impact.BURN,ParticleTypes.SMALL_FLAME,"iron_golem.attack",440),
    OBSIDILITH("bosses_of_mass_destruction:obsidilith",true,0xda72ff,MobEffects.DAMAGE_RESISTANCE,Pattern.STORM,Impact.SLOW,ParticleTypes.PORTAL,"shulker.shoot",480),
    VOID_BLOSSOM("bosses_of_mass_destruction:void_blossom",false,0xff80dd,MobEffects.REGENERATION,Pattern.BLOOM,Impact.POISON,ParticleTypes.SPORE_BLOSSOM_AIR,"bee.sting",520),
    FROSTMAW("mowziesmobs:frostmaw",false,0x4cdeff,MobEffects.DAMAGE_RESISTANCE,Pattern.CONE,Impact.FREEZE,ParticleTypes.SNOWFLAKE,"polar_bear.warning",560),
    FERROUS_WROUGHTNAUT("mowziesmobs:ferrous_wroughtnaut",false,0xff962e,MobEffects.DAMAGE_RESISTANCE,Pattern.ARC,Impact.STUN,ParticleTypes.CRIT,"iron_golem.damage",600),
    UMVUTHI("mowziesmobs:umvuthi",false,0xfff284,MobEffects.DAMAGE_BOOST,Pattern.STORM,Impact.BURN,ParticleTypes.WAX_ON,"firework_rocket.blast",400),
    YETI("block_factorys_bosses:yeti",false,0x53e9ff,MobEffects.MOVEMENT_SPEED,Pattern.WAVE,Impact.FREEZE,ParticleTypes.ITEM_SNOWBALL,"goat.ram_impact",440),
    UNDERWORLD_KNIGHT("block_factorys_bosses:underworld_knight",false,0x44eaff,MobEffects.DAMAGE_BOOST,Pattern.WAVE,Impact.WITHER,ParticleTypes.SOUL_FIRE_FLAME,"player.attack.sweep",480),
    INFERNAL_DRAGON("block_factorys_bosses:infernal_dragon",true,0xffb023,MobEffects.FIRE_RESISTANCE,Pattern.CONE,Impact.BURN,ParticleTypes.FLAME,"ender_dragon.shoot",520),
    SANDWORM("block_factorys_bosses:sandworm",false,0xff9a29,MobEffects.DIG_SPEED,Pattern.PULL,Impact.STUN,ParticleTypes.POOF,"husk.ambient",560),
    KRAKEN("block_factorys_bosses:kraken",false,0x3affe8,MobEffects.WATER_BREATHING,Pattern.BLOOM,Impact.BLIND,ParticleTypes.SQUID_INK,"squid.squirt",600),
    NAGA("twilightforest:naga",false,0xeefa65,MobEffects.MOVEMENT_SPEED,Pattern.RING,Impact.POISON,ParticleTypes.HAPPY_VILLAGER,"creeper.primed",400),
    TWILIGHT_LICH("twilightforest:lich",false,0xb3ff76,MobEffects.ABSORPTION,Pattern.VOLLEY,Impact.WEAK,ParticleTypes.ENCHANT,"illusioner.mirror_move",440),
    MINOSHROOM("twilightforest:minoshroom",false,0xffbe50,MobEffects.SATURATION,Pattern.WAVE,Impact.POISON,ParticleTypes.MYCELIUM,"mooshroom.suspicious_milk",480),
    HYDRA("twilightforest:hydra",false,0xff8336,MobEffects.REGENERATION,Pattern.VOLLEY,Impact.BURN,ParticleTypes.FLAME,"blaze.ambient",520),
    KNIGHT_PHANTOM("twilightforest:knight_phantom",true,0x89ffc8,MobEffects.INVISIBILITY,Pattern.BLOOM,Impact.WEAK,ParticleTypes.SWEEP_ATTACK,"phantom.swoop",560),
    UR_GHAST("twilightforest:ur_ghast",true,0xff412a,MobEffects.SLOW_FALLING,Pattern.METEOR,Impact.WITHER,ParticleTypes.LARGE_SMOKE,"ghast.shoot",600),
    ALPHA_YETI("twilightforest:alpha_yeti",false,0x92ffff,MobEffects.JUMP,Pattern.METEOR,Impact.FREEZE,ParticleTypes.SNOWFLAKE,"ravager.stunned",400),
    SNOW_QUEEN("twilightforest:snow_queen",true,0xf1ffff,MobEffects.MOVEMENT_SPEED,Pattern.STORM,Impact.FREEZE,ParticleTypes.FIREWORK,"allay.ambient_with_item",440);

    public enum Pattern { CONE, VOLLEY, BEAM, ARC, RING, PULL, WAVE, STORM, METEOR, BLOOM }
    public enum Impact { HARM, WITHER, DEAF, FATIGUE, BURN, LIFT, SLOW, WEAK, SHOCK, POISON, FREEZE, STUN, BLIND }
    public final ResourceLocation entity, sound;
    public final boolean hover;
    public final int color, cooldown;
    public final Holder<MobEffect> passive;
    public final Pattern pattern;
    public final Impact impact;
    public final SimpleParticleType particle;

    Signature(String entity, boolean hover, int color, Holder<MobEffect> passive, Pattern pattern,
              Impact impact, SimpleParticleType particle, String sound, int cooldown) {
        this.entity = ResourceLocation.parse(entity);
        this.hover = hover;
        this.color = color;
        this.passive = passive;
        this.pattern = pattern;
        this.impact = impact;
        this.particle = particle;
        this.sound = ResourceLocation.withDefaultNamespace("entity."+sound);
        this.cooldown = cooldown;
    }
    public boolean freezesWater() {
        return this==FROSTMAW || this==YETI || this==ALPHA_YETI || this==SNOW_QUEEN;
    }
    public boolean ignitesOnHit() {
        return this==IGNIS || this==INFERNAL_DRAGON || this==HYDRA || this==NETHERITE_MONSTROSITY;
    }
    public String key() { return name().toLowerCase(Locale.ROOT); }
    public Component label(String field) { return Component.translatable(field+".pocketbosses."+key()); }
    public static Signature infer(ResourceLocation entity) {
        String path = entity.getPath();
        if (path.matches(".*(ice|snow|frost|frozen).*")) return FROSTMAW;
        if (path.matches(".*(fire|lava|flame|infernal|nether).*")) return INFERNAL_DRAGON;
        if (path.matches(".*(ocean|water|sea|aqua).*")) return ELDER_GUARDIAN;
        if (path.matches(".*(void|ender|dark).*")) return OBSIDILITH;
        return KNIGHT_PHANTOM;
    }
}
