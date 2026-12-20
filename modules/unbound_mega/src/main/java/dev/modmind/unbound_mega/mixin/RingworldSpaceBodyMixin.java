package dev.modmind.unbound_mega.mixin;

import dev.modmind.unbound_mega.compat.unbound.MegaAddon;
import java.util.ArrayList;
import java.util.List;
import me.moltea.unbound.client.space.SpaceSky;
import me.moltea.unbound.space.SpaceMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hides Unbound's default spherical planet globe/rim for the Ringworld SpaceBody
 * so only our colossal 3D Sun-wrapping Ringworld Halo + Docking Gateway renders,
 * while preserving native SpaceMap navigation, HUD markers, autopilot, takeoff, and landing.
 */
@Mixin(value = SpaceSky.class, remap = false)
public abstract class RingworldSpaceBodyMixin {
    @Redirect(
            method = "buildBodies",
            at = @At(
                    value = "INVOKE",
                    target = "Lme/moltea/unbound/space/SpaceMap;bodies(Lnet/minecraft/resources/ResourceKey;)Ljava/util/List;"
            )
    )
    private static List<SpaceMap.Body> unboundMega$hideRingworldGlobe(ResourceKey<Level> space) {
        List<SpaceMap.Body> raw = SpaceMap.bodies(space);
        if (raw == null || raw.isEmpty()) return raw;
        List<SpaceMap.Body> filtered = null;
        for (int i = 0; i < raw.size(); i++) {
            SpaceMap.Body body = raw.get(i);
            if (MegaAddon.isRingworldBody(body.id(), body.center())) {
                if (filtered == null) filtered = new ArrayList<>(raw.subList(0, i));
            } else if (filtered != null) {
                filtered.add(body);
            }
        }
        return filtered != null ? filtered : raw;
    }
}
