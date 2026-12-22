package io.github.profetgit.profetsbackpack.old.client;

import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/** Finds a bag's flat icon: the item model lists one per colour under the numbers 1 (undyed) to 17, which no real bag has. */
public final class FlatIcon {
    private FlatIcon() {}

    public static BakedModel of(BakedModel model, ItemStack bag) {
        DyeColor color = Bags.color(bag);
        ItemStack marked = new ItemStack(bag.getItem());
        int number = color == null ? 1 : color.getId() + 2;
//? if >=1.21 {
        marked.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(number));
//?} else {
/*        marked.getOrCreateTag().putInt("CustomModelData", number);
*///?}
        BakedModel flat = model.getOverrides().resolve(model, marked, null, null, 0);
        return flat == null ? model : flat;
    }
}
