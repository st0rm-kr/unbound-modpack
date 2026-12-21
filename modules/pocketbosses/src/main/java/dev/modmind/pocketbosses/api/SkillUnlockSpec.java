package dev.modmind.pocketbosses.api;

import net.minecraft.resources.ResourceLocation;

public record SkillUnlockSpec(ResourceLocation skillId, PetSkillSlot slot, int requiredLevel) {
    public boolean available(PetProgressionData data) {
        return data.level() >= requiredLevel || data.unlockedSkills().contains(skillId);
    }
}
