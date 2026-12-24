package dev.modmind.unbound_integration.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import net.minecraft.tags.TagLoader.EntryWithSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Repair malformed upstream entries before tag resolution, preserving other packs' additions. */
@Mixin(TagLoader.class)
public abstract class IngredientTagSourceMixin {
    @Shadow @Final private String directory;

    @Inject(method = "load", at = @At("RETURN"))
    private void unbound$repairEntries(ResourceManager resources,
            CallbackInfoReturnable<Map<ResourceLocation, List<EntryWithSource>>> cir) {
        boolean blocks = directory.equals("tags/block");
        if (!blocks && !directory.equals("tags/item")) return;
        var tags = cir.getReturnValue();
        var furniture = tags.get(ResourceLocation.parse(blocks
                ? "carryon:block_blacklist" : "kaleidoscope_cookery:cookery_mod_items"));
        if (furniture != null) furniture.replaceAll(source -> {
            var entry = source.entry();
            var id = entry.getId();
            // Quark wood types register only if the optional integration is present.
            if (source.source().equals("mod/kaleidoscope_cookery") && !entry.isTag()
                    && id.getNamespace().equals("kaleidoscope_cookery") && id.getPath().startsWith("kalc/quark/")) {
                return new EntryWithSource(TagEntry.optionalElement(id), source.source(), source.remove());
            }
            return source;
        });
        if (!blocks) return;
        var crops = tags.get(ResourceLocation.parse("sereneseasons:autumn_crops"));
        if (crops != null) crops.replaceAll(source -> {
            // The item is celery_seeds, the crop block is celery.
            if (source.source().equals("mod/dumplings_delight") && !source.entry().isTag()
                    && source.entry().getId().toString().equals("dumplings_delight:celery_seeds")) {
                return new EntryWithSource(TagEntry.element(ResourceLocation.parse("dumplings_delight:celery")),
                        source.source(), source.remove());
            }
            return source;
        });
    }
}
