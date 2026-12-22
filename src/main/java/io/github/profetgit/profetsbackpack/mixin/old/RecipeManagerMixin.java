package io.github.profetgit.profetsbackpack.mixin.old;

import com.google.gson.JsonElement;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Gadgets a pack has switched off have no recipe. */
@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin {
    @ModifyVariable(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"), argsOnly = true)
    private Map<ResourceLocation, JsonElement> profets_backpack$leaveOut(Map<ResourceLocation, JsonElement> recipes) {
        Map<ResourceLocation, JsonElement> kept = new HashMap<>(recipes);
        kept.keySet().removeIf(Gadgets::switchedOff);
        return kept;
    }
}
