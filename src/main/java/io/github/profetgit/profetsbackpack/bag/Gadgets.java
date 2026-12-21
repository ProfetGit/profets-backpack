package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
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

    private Gadgets() {}

    private static Item item(String id) {
        return new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ProfetsBackpack.id(id))).stacksTo(1)) {
            @Override
            @SuppressWarnings("deprecation")
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                        Consumer<Component> builder, TooltipFlag flag) {
                builder.accept(Component.translatable("tooltip.profets_backpack." + id + ".1").withStyle(ChatFormatting.GRAY));
                builder.accept(Component.translatable("tooltip.profets_backpack." + id + ".2").withStyle(ChatFormatting.DARK_GRAY));
            }
        };
    }

    static void register() {
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("magnet"), MAGNET);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("refill"), REFILL);
        Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id("bedroll"), BEDROLL);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> {
            out.accept(MAGNET);
            out.accept(REFILL);
            out.accept(BEDROLL);
        });
    }

    /** A gadget goes in one slot only once per bag. */
    public static boolean accepts(Container container, int slot, ItemStack stack) {
        if (!stack.is(TAG)) return false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (i != slot && container.getItem(i).is(stack.getItem())) return false;
        }
        return true;
    }

    public static boolean has(ItemStack bag, Item gadget) {
        ItemContainerContents contents = bag.get(Bags.GADGETS);
        if (contents == null) return false;
        return contents.nonEmptyItemCopyStream().anyMatch(stack -> stack.is(gadget));
    }

    public static boolean magnetOn(ItemStack bag) {
        return bag.getOrDefault(Bags.MAGNET_ON, true);
    }
}
