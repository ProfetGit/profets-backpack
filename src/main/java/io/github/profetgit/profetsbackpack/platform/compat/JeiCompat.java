package io.github.profetgit.profetsbackpack.platform.compat;

import io.github.profetgit.profetsbackpack.client.BagScreen;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
//? if <26.1 {
/*import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import net.minecraft.world.item.DyeColor;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Just Enough Items, when it is there (it loads this class itself): its plus button fills the bag's crafting grid, from the bag and the inventory. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    public static IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return ProfetsBackpack.id("jei");
    }

    /**
     * A dyed bag is its own entry to JEI, or looking up the plain bag lists the dye recipes too and the one that makes it from
     * leather ends up pages down. Before 26.1 only a leather bag comes out of the dye recipes JEI is shown.
     */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
//? if >=26.1 {
        for (Tier tier : Tier.values()) registration.registerFromDataComponentTypes(Bags.item(tier), (net.minecraft.core.component.DataComponentType<?>) Bags.COLOR.type);
//?} else {
/*        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, Bags.item(Tier.LEATHER), (IIngredientSubtypeInterpreter<ItemStack>) (stack, context) -> {
            DyeColor color = Bags.color(stack);
            return color == null ? IIngredientSubtypeInterpreter.NONE : color.getName();
        });
*///?}
    }

    /** What a dyed bag is used for is what the plain one is used for: the recipes only name the plain one. */
    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addTypedRecipeManagerPlugin(RecipeTypes.CRAFTING, asPlain(RecipeTypes.CRAFTING));
        registration.addTypedRecipeManagerPlugin(RecipeTypes.SMITHING, asPlain(RecipeTypes.SMITHING));
    }

    private static boolean dyedEntry(ItemStack stack) {
//? if >=26.1 {
        return Bags.isBag(stack) && Bags.color(stack) != null;
//?} else {
/*        return stack.is(Bags.item(Tier.LEATHER)) && Bags.color(stack) != null;
*///?}
    }

    private static <T> ISimpleRecipeManagerPlugin<T> asPlain(IRecipeType<T> type) {
        return new ISimpleRecipeManagerPlugin<T>() {
            @Override
            public boolean isHandledInput(ITypedIngredient<?> ingredient) {
                return ingredient.getItemStack().filter(JeiCompat::dyedEntry).isPresent();
            }

            @Override
            public boolean isHandledOutput(ITypedIngredient<?> ingredient) {
                return false;
            }

            @Override
            public List<T> getRecipesForInput(ITypedIngredient<?> ingredient) {
                ItemStack plain = ingredient.getItemStack().orElseThrow().copy();
                Bags.COLOR.remove(plain);
                var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, plain);
                return runtime.getRecipeManager().createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
            }

            @Override
            public List<T> getRecipesForOutput(ITypedIngredient<?> ingredient) {
                return List.of();
            }

            @Override
            public List<T> getAllRecipes() {
                return List.of();
            }
        };
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (Gadgets.enabled(Gadgets.CRAFTING)) registration.addCraftingStation(RecipeTypes.CRAFTING, Gadgets.CRAFTING);
    }

    /** JEI's item list keeps clear of the two tabs. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(BagScreen.class, new IGuiContainerHandler<BagScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(BagScreen screen) {
                return screen.tabs();
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new IRecipeTransferInfo<BagMenu, RecipeHolder<CraftingRecipe>>() {
            @Override
            public Class<? extends BagMenu> getContainerClass() {
                return BagMenu.class;
            }

            @Override
            public Optional<MenuType<BagMenu>> getMenuType() {
                return Optional.of(Bags.MENU);
            }

            @Override
            public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
                return RecipeTypes.CRAFTING;
            }

            @Override
            public boolean canHandle(BagMenu menu, RecipeHolder<CraftingRecipe> recipe) {
                return menu.crafting();
            }

            @Override
            public List<Slot> getRecipeSlots(BagMenu menu, RecipeHolder<CraftingRecipe> recipe) {
                return menu.slots.subList(menu.craftIndex() + 1, menu.craftIndex() + 10);
            }

            /** Your own slots first: what was left on the grid goes back there before it goes into the bag. */
            @Override
            public List<Slot> getInventorySlots(BagMenu menu, RecipeHolder<CraftingRecipe> recipe) {
                int own = menu.getRowCount() * 9;
                List<Slot> slots = new ArrayList<>(menu.slots.subList(own, own + 36));
                slots.addAll(menu.slots.subList(0, own));
                return slots;
            }
        });
    }
}
