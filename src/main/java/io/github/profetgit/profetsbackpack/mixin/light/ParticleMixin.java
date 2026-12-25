package io.github.profetgit.profetsbackpack.mixin.light;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Particles take the lantern's light where they are. The game asks for their block's, and in a full block that is none: crumbs in a wall were black. */
@Mixin(Particle.class)
public abstract class ParticleMixin {
    @Shadow protected double x;
    @Shadow protected double y;
    @Shadow protected double z;

//? if >=26.1 {
    @ModifyReturnValue(method = "getLightCoords", at = @At("RETURN"))
//?} else {
/*    @ModifyReturnValue(method = "getLightColor", at = @At("RETURN"))
*///?}
    private int profets_backpack$light(int coords) {
        return LanternLight.light(x, y, z, coords);
    }
}
