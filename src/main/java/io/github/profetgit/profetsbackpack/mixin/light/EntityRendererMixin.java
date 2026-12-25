package io.github.profetgit.profetsbackpack.mixin.light;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Lights entities, what they hold and wear, and the first-person hands: all of them take their light from here. Around what other mods add. */
@Mixin(value = EntityRenderer.class, priority = 1500)
public abstract class EntityRendererMixin {
    @WrapMethod(method = "getPackedLightCoords")
    private int profets_backpack$light(Entity entity, float partial, Operation<Integer> original) {
        return LanternLight.light(entity, partial, original.call(entity, partial));
    }
}
