package dev.modmind.unbound_mega.core.state;

import dev.modmind.unbound_mega_api.compat.TargetKind;
import dev.modmind.unbound_mega_api.definition.OrbitRole;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public record CommissionedProject(ResourceLocation id, ResourceLocation targetId, ResourceLocation systemId,
        TargetKind targetKind, OrbitRole orbitRole, ResourceLocation blueprintType, int zoneIndex,
        UUID commissionedBy, long commissionedAt) {
    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putString("id", id.toString());
        tag.putString("target", targetId.toString());
        tag.putString("system", systemId.toString());
        tag.putString("kind", targetKind.name());
        tag.putString("orbit", orbitRole.name());
        tag.putString("blueprint", blueprintType.toString());
        tag.putInt("zone", zoneIndex);
        tag.putUUID("by", commissionedBy);
        tag.putLong("at", commissionedAt);
        return tag;
    }

    public static CommissionedProject load(CompoundTag tag) {
        return new CommissionedProject(ResourceLocation.parse(tag.getString("id")), ResourceLocation.parse(tag.getString("target")),
                ResourceLocation.parse(tag.getString("system")), TargetKind.valueOf(tag.getString("kind")),
                OrbitRole.valueOf(tag.getString("orbit")), ResourceLocation.parse(tag.getString("blueprint")),
                tag.getInt("zone"), tag.getUUID("by"), tag.getLong("at"));
    }
}
