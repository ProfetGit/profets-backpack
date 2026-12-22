package io.github.profetgit.profetsbackpack.old;

import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * Upgrading and dyeing before the game had a recipe that keeps what an item holds: the bag in the grid comes out as the
 * result's kind, or keeps its kind and takes the result's colour.
 */
public final class Refit extends ShapelessRecipe {
    public static RecipeSerializer<Refit> SERIALIZER;

    private final ItemStack shown;

    private ItemStack refit(ItemStack bag) {
        if (bag.isEmpty()) return shown.copy();
        DyeColor color = Bags.color(shown);
        if (color == null) return Refit.as(bag, shown);
        ItemStack out = bag.copy();
        out.setCount(1);
        Bags.COLOR.set(out, color);
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

//? if >=1.21 {
    private Refit(ShapelessRecipe like) {
        super(like.getGroup(), like.category(), like.getResultItem(net.minecraft.core.RegistryAccess.EMPTY), like.getIngredients());
        shown = like.getResultItem(net.minecraft.core.RegistryAccess.EMPTY);
    }

    private static ItemStack as(ItemStack bag, ItemStack kind) {
        return bag.transmuteCopy(kind.getItem(), 1);
    }

    @Override
    public ItemStack assemble(net.minecraft.world.item.crafting.CraftingInput in, net.minecraft.core.HolderLookup.Provider registries) {
        return refit(in.items().stream().filter(Bags::isBag).findFirst().orElse(ItemStack.EMPTY));
    }

    public static RecipeSerializer<Refit> serializer() {
        return SERIALIZER = new RecipeSerializer<>() {
            @Override
            public com.mojang.serialization.MapCodec<Refit> codec() {
                return RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(Refit::new, r -> r);
            }

            @Override
            public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Refit> streamCodec() {
                return RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(Refit::new, r -> r);
            }
        };
    }
//?} else {
/*    private Refit(ShapelessRecipe like, ItemStack result) {
        super(like.getId(), like.getGroup(), like.category(), result, like.getIngredients());
        shown = result;
    }

    private static ItemStack as(ItemStack bag, ItemStack kind) {
        ItemStack out = new ItemStack(kind.getItem());
        if (bag.getTag() != null) out.setTag(bag.getTag().copy());
        return out;
    }

    @Override
    public ItemStack assemble(net.minecraft.world.inventory.CraftingContainer in, net.minecraft.core.RegistryAccess registries) {
        return refit(in.getItems().stream().filter(Bags::isBag).findFirst().orElse(ItemStack.EMPTY));
    }

    public static RecipeSerializer<Refit> serializer() {
        return SERIALIZER = new RecipeSerializer<>() {
            @Override
            public Refit fromJson(net.minecraft.resources.ResourceLocation id, com.google.gson.JsonObject json) {
                ShapelessRecipe like = RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json);
                ItemStack result = like.getResultItem(net.minecraft.core.RegistryAccess.EMPTY).copy();
                if (json.has("color")) Bags.COLOR.set(result, DyeColor.byName(json.get("color").getAsString(), null));
                return new Refit(like, result);
            }

            @Override
            public Refit fromNetwork(net.minecraft.resources.ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
                ShapelessRecipe like = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf);
                return new Refit(like, like.getResultItem(net.minecraft.core.RegistryAccess.EMPTY));
            }

            @Override
            public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, Refit recipe) {
                RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
            }
        };
    }
*///?}
}
