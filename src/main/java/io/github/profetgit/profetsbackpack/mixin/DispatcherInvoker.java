package io.github.profetgit.profetsbackpack.mixin;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Opens the package-private {@code put} so the bags can be washed in a water cauldron. */
@Mixin(CauldronInteraction.Dispatcher.class)
public interface DispatcherInvoker {
    @Invoker("put")
    void profets$put(Item item, CauldronInteraction interaction);
}
