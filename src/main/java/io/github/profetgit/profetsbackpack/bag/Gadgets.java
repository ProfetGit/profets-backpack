package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.5 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}

/** The gadget items and what the side slots of a bag accept. */
public final class Gadgets {
    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, ProfetsBackpack.id("gadgets"));
    /** Made when the loader is at the items ({@link #register}). */
    public static Item MAGNET, REFILL, BEDROLL, POCKETS, VOID, CRAFTING, SNACK;
    /** In the order an empty slot shows them. */
    public static final List<String> IDS = List.of("magnet", "refill", "bedroll", "snack", "crafting", "pockets", "void");

    private Gadgets() {}

    private static Item item(String id) {
        return new Item(new Item.Properties()
//? if >=1.21.2 {
            .setId(ResourceKey.create(Registries.ITEM, ProfetsBackpack.id(id)))
//?}
            .stacksTo(1)) {
//? if >=1.21.5 {
            @Override
            @SuppressWarnings("deprecation")
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                        Consumer<Component> builder, TooltipFlag flag) {
                tooltip(id, builder);
            }
//?} else if >=1.21 {
/*            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
                tooltip(id, lines::add);
            }
*///?} else {
/*            @Override
            public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
                tooltip(id, lines::add);
            }
*///?}
        };
    }

    private static void tooltip(String id, Consumer<Component> builder) {
        builder.accept(Component.translatable("tooltip.profets_backpack." + id + ".1").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.profets_backpack." + id + ".2").withStyle(ChatFormatting.DARK_GRAY));
        if (!Config.gadgetEnabled(id)) builder.accept(Component.translatable("tooltip.profets_backpack.disabled").withStyle(ChatFormatting.RED));
    }

    static void register(Bags.Registrar to) {
        to.add(Registries.ITEM, "magnet", () -> MAGNET = item("magnet"));
        to.add(Registries.ITEM, "refill", () -> REFILL = item("refill"));
        to.add(Registries.ITEM, "bedroll", () -> BEDROLL = item("bedroll"));
        to.add(Registries.ITEM, "pockets", () -> POCKETS = item("pockets"));
        to.add(Registries.ITEM, "void", () -> VOID = item("void"));
        to.add(Registries.ITEM, "crafting", () -> CRAFTING = item("crafting"));
        to.add(Registries.ITEM, "snack", () -> SNACK = item("snack"));
    }

    /** A gadget goes in one slot only once per bag. */
    public static boolean accepts(Container container, int slot, ItemStack stack) {
        if (!stack.is(TAG) || !enabled(stack.getItem())) return false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (i != slot && container.getItem(i).is(stack.getItem())) return false;
        }
        return true;
    }

    public static boolean has(ItemStack bag, Item gadget) {
        return !find(bag, gadget).isEmpty();
    }

    /** The same, asked of the gadget slots of an open screen. */
    public static boolean holds(Container gadgets, Item gadget) {
        return !find(gadgets, gadget).isEmpty();
    }

    static ItemStack find(Container gadgets, Item gadget) {
        for (int i = 0; i < gadgets.getContainerSize(); i++) if (gadgets.getItem(i).is(gadget) && enabled(gadget)) return gadgets.getItem(i);
        return ItemStack.EMPTY;
    }

    static ItemStack find(ItemStack bag, Item gadget) {
        if (!enabled(gadget)) return ItemStack.EMPTY;
        for (ItemStack stack : Bags.GADGETS.getOr(bag, List.of())) if (stack.is(gadget)) return stack;
        return ItemStack.EMPTY;
    }

    public static boolean enabled(Item gadget) {
        return Config.gadgetEnabled(BuiltInRegistries.ITEM.getKey(gadget).getPath());
    }

    /** How many of this fit in one slot of a bag; things that don't stack never do. */
    static int limit(boolean pockets, ItemStack stack) {
        int normal = stack.getMaxStackSize();
        return pockets && normal > 1 ? normal * Config.stackMultiplier() : normal;
    }

    /** Whether the bag may hold this at all. */
    static boolean allowed(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems() && !Config.banned(stack);
    }

    /** The list on a magnet or void gadget. */
    static List<ItemStack> list(ItemStack gadget) {
        return Comp.filled(Bags.FILTER, gadget);
    }

    /** The same with its empty places, always {@link GadgetContainer#FILTER_SIZE} of them. */
    public static List<ItemStack> places(ItemStack gadget) {
        List<ItemStack> all = new ArrayList<>(Bags.FILTER.getOr(gadget, List.of()));
        while (all.size() < GadgetContainer.FILTER_SIZE) all.add(ItemStack.EMPTY);
        return all;
    }

    public static boolean listed(ItemStack gadget, ItemStack stack) {
        return list(gadget).stream().anyMatch(entry -> entry.is(stack.getItem()));
    }

    /** Whether a recipe of ours makes a gadget the pack has switched off: the game then leaves it out ({@code RecipeManagerMixin}). */
    public static boolean switchedOff(Identifier recipe) {
        return recipe.getNamespace().equals(ProfetsBackpack.ID) && IDS.contains(recipe.getPath()) && !Config.gadgetEnabled(recipe.getPath());
    }

    public static boolean magnetOn(ItemStack bag) {
        return Bags.MAGNET_ON.getOr(bag, true);
    }
}
