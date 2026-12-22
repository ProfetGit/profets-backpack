package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gadgets a pack has switched off have no recipe. */
@Mixin(RecipeMap.class)
abstract class RecipeMapMixin {
    @ModifyExpressionValue(method = "create(Lnet/minecraft/core/HolderLookup;)Lnet/minecraft/world/item/crafting/RecipeMap;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;"))
    private static Stream<Holder.Reference<Recipe<?>>> profets_backpack$leaveOut(Stream<Holder.Reference<Recipe<?>>> recipes) {
        return recipes.filter(recipe -> !Gadgets.switchedOff(recipe.key().identifier()));
    }
}
