package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.world.item.crafting.TransmuteResult;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The game draws one of the material however many the recipe asks for, so the iron bag read as one ingot in recipe lists. */
@Mixin(TransmuteRecipe.class)
abstract class TransmuteRecipeMixin {
    @Shadow @Final private Ingredient material;
    @Shadow @Final private MinMaxBounds.Ints materialCount;
    @Shadow @Final private TransmuteResult result;

    @ModifyReturnValue(method = "display", at = @At("RETURN"))
    private List<RecipeDisplay> profets_backpack$everyOne(List<RecipeDisplay> displays) {
        int more = materialCount.min().orElse(1) - 1;
        if (more == 0 || result.item().filter(item -> item.value() instanceof BagItem).isEmpty()) return displays;
        return displays.stream().<RecipeDisplay>map(display -> {
            ShapelessCraftingRecipeDisplay shapeless = (ShapelessCraftingRecipeDisplay) display;
            List<SlotDisplay> slots = new ArrayList<>(shapeless.ingredients());
            slots.addAll(Collections.nCopies(more, material.display()));
            return new ShapelessCraftingRecipeDisplay(slots, shapeless.result(), shapeless.craftingStation());
        }).toList();
    }
}
