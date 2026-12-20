package dev.modmind.unbound_integration.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets="me.moltea.unbound.client.gui.JournalScreen$Box", remap=false)
public interface JournalBox {
    @Accessor("x") int integration$x();
    @Accessor("y") int integration$y();
    @Accessor("w") int integration$w();
    @Accessor("h") int integration$h();
}
