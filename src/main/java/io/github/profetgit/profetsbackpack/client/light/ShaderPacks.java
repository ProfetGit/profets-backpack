package io.github.profetgit.profetsbackpack.client.light;

import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import java.util.function.BooleanSupplier;
import io.github.profetgit.profetsbackpack.platform.Platform;

/** Whether Iris is drawing the world with a shader pack. Its API is reached by name, so Iris stays optional at build time too. */
final class ShaderPacks {
    private static final BooleanSupplier IN_USE = find();

    private ShaderPacks() {}

    static boolean inUse() {
        return IN_USE.getAsBoolean();
    }

    private static BooleanSupplier find() {
        if (!Platform.get().isModLoaded("iris") && !Platform.get().isModLoaded("oculus")) return () -> false;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            var inUse = api.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) inUse.invoke(iris);
                } catch (ReflectiveOperationException e) {
                    return false;
                }
            };
        } catch (ReflectiveOperationException e) {
            ProfetsBackpackClient.LOG.warn("Iris is installed but its API looks different; lantern light may be missing with shader packs: {}", e.toString());
            return () -> false;
        }
    }
}
