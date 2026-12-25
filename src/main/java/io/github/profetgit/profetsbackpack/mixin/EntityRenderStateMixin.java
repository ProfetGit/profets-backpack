package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.client.DrawnState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
abstract class EntityRenderStateMixin implements DrawnState {
    @Unique private ItemStack profets_backpack$bag = ItemStack.EMPTY;
    @Unique private boolean profets_backpack$covered;
    @Unique private Object profets_backpack$move;

    @Override
    public Object profets_backpack$move() {
        return profets_backpack$move;
    }

    @Override
    public void profets_backpack$move(Object move) {
        profets_backpack$move = move;
    }

    @Override
    public ItemStack profets_backpack$bag() {
        return profets_backpack$bag;
    }

    @Override
    public void profets_backpack$bag(ItemStack bag) {
        profets_backpack$bag = bag;
    }

    @Override
    public boolean profets_backpack$covered() {
        return profets_backpack$covered;
    }

    @Override
    public void profets_backpack$covered(boolean covered) {
        profets_backpack$covered = covered;
    }
}
