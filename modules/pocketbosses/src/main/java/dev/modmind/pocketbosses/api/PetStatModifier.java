package dev.modmind.pocketbosses.api;

public record PetStatModifier(double bonusMaxHp, double bonusAttack, double bonusArmor, double cooldownMultiplier) {
    public static final PetStatModifier NONE = new PetStatModifier(0,0,0,1);
    public PetStatModifier combine(PetStatModifier other) {
        return new PetStatModifier(bonusMaxHp+other.bonusMaxHp, bonusAttack+other.bonusAttack,
            bonusArmor+other.bonusArmor,cooldownMultiplier*other.cooldownMultiplier);
    }
}
