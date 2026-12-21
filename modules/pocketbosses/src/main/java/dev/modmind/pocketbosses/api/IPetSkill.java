package dev.modmind.pocketbosses.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import dev.modmind.pocketbosses.PocketBossEntity;

public interface IPetSkill {
    ResourceLocation id();
    PetSkillSlot slot();
    void execute(PocketBossEntity pet, ServerPlayer owner);
}
