package io.github.profetgit.profetsbackpack.platform.compat;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.platform.Platform;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Mods that show your own body through your own eyes: "First-person Model" (tr7zw) and "First Person" (OnlyJugs), both
 * under the id {@code firstperson}. The first says through its API whether it is switched on; the second is always on.
 */
public final class FirstPersonBody {
    private static final boolean INSTALLED = Platform.get().isModLoaded("firstperson");
    private static final MethodHandle ENABLED = INSTALLED ? enabled() : null;

    private FirstPersonBody() {}

    /** Whether your own body is on screen when you look through your own eyes. */
    public static boolean shown() {
        if (ENABLED == null) return INSTALLED;
        try {
            return (boolean) ENABLED.invokeExact();
        } catch (Throwable e) {
            return true;
        }
    }

    private static MethodHandle enabled() {
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("dev.tr7zw.firstperson.api.FirstPersonAPI"),
                "isEnabled", MethodType.methodType(boolean.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            ProfetsBackpack.LOG.info("first person body: nothing to ask, taking it as always shown ({})", e.toString());
            return null;
        }
    }
}
