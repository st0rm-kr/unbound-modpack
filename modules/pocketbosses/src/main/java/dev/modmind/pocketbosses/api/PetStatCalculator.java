package dev.modmind.pocketbosses.api;

public final class PetStatCalculator {
    private PetStatCalculator() {}
    public record Multipliers(double hp, double attack, double armor, double speed, double cooldown) {
        public static final Multipliers DEFAULT = new Multipliers(1,1,1,1,1);
    }
    public static BossBaseStats calculate(BossBaseStats base, PetProgressionData data,
                                          PetEquipmentInventory inventory, Multipliers config) {
        return calculate(base,data.level(),inventory.modifiers(),config);
    }
    public static BossBaseStats calculate(BossBaseStats base,int level,PetStatModifier gear,Multipliers config) {
        int growth = Math.clamp(level,1,50)-1;
        return new BossBaseStats(Math.max(1,(base.maxHp()+growth*0.8+gear.bonusMaxHp())*config.hp()),
            Math.max(0,(base.attack()+growth*0.12+gear.bonusAttack())*config.attack()),
            Math.max(0,(base.armor()+growth/10+gear.bonusArmor())*config.armor()),
            Math.max(0.01,base.moveSpeed()*config.speed()),
            Math.max(1,(int)Math.round(base.ultimateCooldown()*gear.cooldownMultiplier()*config.cooldown())));
    }
}
