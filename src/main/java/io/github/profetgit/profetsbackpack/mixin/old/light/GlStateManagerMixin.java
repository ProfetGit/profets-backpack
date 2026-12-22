package io.github.profetgit.profetsbackpack.mixin.old.light;

import com.mojang.blaze3d.platform.GlStateManager;
import io.github.profetgit.profetsbackpack.client.light.OldLight;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every shader of the game goes to the driver through here. */
@Mixin(GlStateManager.class)
public abstract class GlStateManagerMixin {
    @ModifyVariable(method = "glShaderSource", at = @At("HEAD"), argsOnly = true, remap = false)
    private static List<String> profets_backpack$patch(List<String> text) {
        String whole = String.join("", text), patched = OldLight.patch(whole);
        return patched == whole ? text : List.of(patched);
    }

    @Inject(method = "glLinkProgram", at = @At("TAIL"), remap = false)
    private static void profets_backpack$linked(int program, CallbackInfo ci) {
        OldLight.linked(program, false);
    }
}
