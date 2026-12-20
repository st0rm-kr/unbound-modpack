package dev.modmind.unbound_mega_api.registry;

import java.util.Objects;

/** A translatable label and its plain, display-only reading. */
public record TelemetryLine(String labelKey, String value) {
    public TelemetryLine {
        Objects.requireNonNull(labelKey, "labelKey");
        Objects.requireNonNull(value, "value");
    }
}
