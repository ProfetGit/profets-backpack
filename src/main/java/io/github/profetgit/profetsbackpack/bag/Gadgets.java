package io.github.profetgit.profetsbackpack.bag;

import com.mojang.serialization.Codec;
import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.List;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.HolderGetter;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.ItemContainerContents;

/** The gadget items and what the side slots of a bag accept. */
public final class Gadgets {
    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, ProfetsBackpack.id("gadgets"));
    public static final Item MAGNET = item("magnet");
    public static final Item REFILL = item("refill");
    public static final Item BEDROLL = item("bedroll");
    public static final Item POCKETS = item("pockets");
    public static final Item VOID = item("void");
    public static final Item CRAFTING = item("crafting");
    public static final Item SNACK = item("snack");
    /** In the order an empty slot shows them. */
    public static final List<String> IDS = List.of("magnet", "refill", "bedroll", "snack", "crafting", "pockets", "void");

    private Gadgets() {}

    private static Item item(String id) {
        return new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ProfetsBackpack.id(id))).stacksTo(1)) {
            @Override
            @SuppressWarnings("deprecation")
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                        Consumer<Component> builder, TooltipFlag flag) {
                builder.accept(Component.translatable("tooltip.profets_backpack." + id + ".1").withStyle(ChatFormatting.GRAY));
                builder.accept(Component.translatable("tooltip.profets_backpack." + id + ".2").withStyle(ChatFormatting.DARK_GRAY));
                if (!Config.gadgetEnabled(id)) builder.accept(Component.translatable("tooltip.profets_backpack.disabled").withStyle(ChatFormatting.RED));
            }
        };
    }

    static void register() {
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("magnet"), MAGNET);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("refill"), REFILL);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("bedroll"), BEDROLL);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("pockets"), POCKETS);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("void"), VOID);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("crafting"), CRAFTING);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("snack"), SNACK);
        ResourceConditions.register(Enabled.TYPE);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> {
            out.accept(MAGNET);
            out.accept(REFILL);
            out.accept(BEDROLL);
            out.accept(SNACK);
            out.accept(CRAFTING);
            out.accept(POCKETS);
            out.accept(VOID);
        });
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
        ItemContainerContents contents = bag.get(Bags.GADGETS);
        if (contents == null || !enabled(gadget)) return false;
        return contents.nonEmptyItemCopyStream().anyMatch(stack -> stack.is(gadget));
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
        ItemContainerContents contents = bag.get(Bags.GADGETS);
        if (contents == null || !enabled(gadget)) return ItemStack.EMPTY;
        return contents.nonEmptyItemCopyStream().filter(stack -> stack.is(gadget)).findFirst().orElse(ItemStack.EMPTY);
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
        return gadget.getOrDefault(Bags.FILTER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList();
    }

    public static boolean listed(ItemStack gadget, ItemStack stack) {
        return list(gadget).stream().anyMatch(entry -> entry.is(stack.getItem()));
    }

    /** A recipe that is only there while the pack allows its gadget. */
    record Enabled(String gadget) implements ResourceCondition {
        static final ResourceConditionType<Enabled> TYPE = ResourceConditionType.create(ProfetsBackpack.id("gadget_enabled"),
            Codec.STRING.fieldOf("gadget").xmap(Enabled::new, Enabled::gadget));

        @Override
        public ResourceConditionType<?> getType() {
            return TYPE;
        }

        @Override
        public boolean test(HolderGetter.Provider registries) {
            return Config.gadgetEnabled(gadget);
        }
    }

    public static boolean magnetOn(ItemStack bag) {
        return bag.getOrDefault(Bags.MAGNET_ON, true);
    }
}
