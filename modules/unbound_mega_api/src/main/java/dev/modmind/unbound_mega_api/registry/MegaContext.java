package dev.modmind.unbound_mega_api.registry;

import dev.modmind.unbound_mega_api.compat.DysonPort;
import dev.modmind.unbound_mega_api.compat.UnboundPort;

/** Engine-supplied context for a lifecycle callback. Telemetry receives only the read view. */
public interface MegaContext extends MegaReadView {
    UnboundPort unbound();
    DysonPort dyson();
}
