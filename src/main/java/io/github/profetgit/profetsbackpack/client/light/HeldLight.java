package io.github.profetgit.profetsbackpack.client.light;

import io.github.profetgit.profetsbackpack.bag.Bags;
import java.lang.reflect.Constructor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Your own lantern under a shader pack: packs light the ground around you from what you hold, every frame and smoothly,
 * and the lantern counts as held in the off hand ({@code mixin/iris/HeldItemMixin}).
 */
public final class HeldLight {
    private static volatile long asked;

    private HeldLight() {}

    /** The running pack reads the light of the off hand. */
    public static void ask() {
        asked = System.nanoTime();
    }

    static boolean asked() {
        return asked != 0 && System.nanoTime() - asked < 2_000_000_000L;
    }

    /** The lantern on the bag you wear or hold while it shines, or empty. */
    public static ItemStack lantern() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isUnderWater() || player.isSpectator()) return ItemStack.EMPTY;
        return Bags.lantern(Bags.shining(player));
    }

    /** Iris' own kind of id, made by name so Iris stays optional. */
    public static @Nullable Object id(ItemStack stack) {
        try {
            Constructor<?> make = Class.forName("net.irisshaders.iris.shaderpack.materialmap.NamespacedId").getConstructor(String.class, String.class);
            Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            return make.newInstance(id.getNamespace(), id.getPath());
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
