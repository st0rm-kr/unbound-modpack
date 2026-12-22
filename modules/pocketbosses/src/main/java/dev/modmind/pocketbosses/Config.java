package dev.modmind.pocketbosses;

import net.neoforged.neoforge.common.ModConfigSpec;
import dev.modmind.pocketbosses.api.PetStatCalculator;

public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue DROP = B.defineInRange("repeatKillEggDropChance",.15,0,1);
    public static final ModConfigSpec.BooleanValue TAGS = B.define("autoSupportTaggedBosses",false);
    public static final ModConfigSpec.BooleanValue TERRAIN = B.define("allowUltimateTerrainDamage",false);
    public static final ModConfigSpec.ConfigValue<String> CATALYST = B.define("revivalCatalyst","minecraft:golden_apple");
    private static final ModConfigSpec.DoubleValue HP = multiplier("healthMultiplier"), ATTACK = multiplier("attackMultiplier"),
        ARMOR = multiplier("armorMultiplier"), SPEED = multiplier("speedMultiplier"), CD = multiplier("cooldownMultiplier");
    private static ModConfigSpec.DoubleValue multiplier(String key) { return B.defineInRange(key,1d,0.1,10); }
    public static final ModConfigSpec COMMON = B.build();
    private static final ModConfigSpec.Builder C = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue HUD = C.define("showPetHud",true);
    public static final ModConfigSpec.BooleanValue GLOW = C.define("emissiveEyes",true);
    public static final ModConfigSpec CLIENT = C.build();
    public static PetStatCalculator.Multipliers multipliers() {
        return new PetStatCalculator.Multipliers(HP.get(),ATTACK.get(),ARMOR.get(),SPEED.get(),CD.get());
    }
}
