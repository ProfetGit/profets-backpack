package io.github.profetgit.profetsbackpack.mixin.old;

import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.20.1 keeps a container's list to itself. */
@Mixin(SimpleContainer.class)
public interface SimpleContainerAccessor {
    @Accessor("items")
    NonNullList<ItemStack> profets_backpack$items();
}
