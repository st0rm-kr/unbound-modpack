package dev.modmind.unbound_mega.client.render;

import java.util.function.BooleanSupplier;

public final class ShaderPass {
    public static final BooleanSupplier SHADOW = probe("isRenderingShadowPass");
    public static final BooleanSupplier PACK = probe("isShaderPackInUse");

    private static BooleanSupplier probe(String method) {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var instance = api.getMethod("getInstance").invoke(null);
            var query = api.getMethod(method);
            return () -> {
                try {
                    return Boolean.TRUE.equals(query.invoke(instance));
                } catch (ReflectiveOperationException | LinkageError ignored) {
                    return false;
                }
            };
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return () -> false;
        }
    }
}
