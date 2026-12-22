package dev.modmind.pocketbosses.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;

/** Both eggs and cores carry this same version-tolerant component. */
public record PetSnapshotComponent(ResourceLocation bossId, Optional<UUID> ownerUuid, Optional<Component> customName,
        PetProgressionData progression, PetEquipmentInventory equipment, int cooldown, boolean sitting,
        int tint, Optional<UUID> identity) {
    public static final Codec<PetSnapshotComponent> CODEC = RecordCodecBuilder.create(b -> b.group(
        ResourceLocation.CODEC.fieldOf("boss").forGetter(PetSnapshotComponent::bossId),
        UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(PetSnapshotComponent::ownerUuid),
        ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(PetSnapshotComponent::customName),
        PetProgressionData.CODEC.optionalFieldOf("progression",PetProgressionData.NEW).forGetter(PetSnapshotComponent::progression),
        PetEquipmentInventory.CODEC.optionalFieldOf("equipment",PetEquipmentInventory.EMPTY).forGetter(PetSnapshotComponent::equipment),
        Codec.INT.optionalFieldOf("cooldown",0).forGetter(PetSnapshotComponent::cooldown),
        Codec.BOOL.optionalFieldOf("sitting",false).forGetter(PetSnapshotComponent::sitting),
        Codec.INT.optionalFieldOf("tint",0xffffff).forGetter(PetSnapshotComponent::tint),
        UUIDUtil.CODEC.optionalFieldOf("identity").forGetter(PetSnapshotComponent::identity)
    ).apply(b,PetSnapshotComponent::new));

    public static PetSnapshotComponent fresh(ResourceLocation id, UUID owner, int tint) {
        return fresh(id,owner,tint,Optional.empty());
    }
    public static PetSnapshotComponent fresh(ResourceLocation id,UUID owner,int tint,Optional<UUID> identity) {
        return new PetSnapshotComponent(id,Optional.ofNullable(owner),Optional.empty(),PetProgressionData.NEW,
            PetEquipmentInventory.EMPTY,0,false,tint,identity);
    }
}
