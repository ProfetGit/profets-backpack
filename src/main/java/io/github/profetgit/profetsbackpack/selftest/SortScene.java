package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** Tidy Pockets sorting the bag, by its button and by a middle click: nothing leaves its own slot. Run with --addon tidy. */
final class SortScene {
    private SortScene() {}

    private static final int MIDDLE = 2;
    private static String special = "", totals = "", now = "", result = "";

    static void sort(Script s) {
        s.run(mc -> {
            mc.options.guiScale().set(3);
            mc.resizeGui();
        }).server(server -> Scenarios.command(server, "gamemode survival @p"));
        round(s, "button", List.of(Gadgets.MAGNET, Gadgets.CRAFTING, Gadgets.REFILL), false);
        round(s, "middle click", List.of(Gadgets.MAGNET, Gadgets.CRAFTING, Gadgets.POCKETS), true);
    }

    private static void round(Script s, String name, List<Item> gadgets, boolean big) {
        String shot = "sort-" + name.replace(' ', '-');
        s.run(mc -> mc.player.closeContainer()).waitTicks(5).server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.getInventory().clearContent();
            ItemStack bag = new ItemStack(Bags.item(Tier.NETHERITE));
            Bags.GADGETS.set(bag, gadgets.stream().map(ItemStack::new).toList());
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.OAK_PLANKS, big ? 64 : 12),
                new ItemStack(Items.DIRT, 10), ItemStack.EMPTY, new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.APPLE, 3), new ItemStack(Items.DIRT, 20))));
            if (big) Bags.EXTRA.set(bag, List.of(192));
            Bags.put(p, bag);
        }).waitTicks(10);
        Scenarios.openKey(s);
        s.waitTicks(10).server(server -> {
            BagMenu menu = menu(server);
            menu.getSlot(menu.craftIndex() + 5).set(new ItemStack(Items.OAK_PLANKS));
            menu.broadcastChanges();
        }).waitTicks(10).server(server -> {
            special = special(menu(server));
            totals = totals(server);
        }).capture(shot + "-1-before", 1).waitTicks(4);
        if (name.equals("button")) s.run(mc -> ExtraScenes.point(mc, button(mc).getX() + 5, button(mc).getY() + 5));
        else s.run(mc -> ExtraScenes.point(mc, left(mc) + mc.player.containerMenu.getSlot(1).x + 8, top(mc) + mc.player.containerMenu.getSlot(1).y + 8));
        s.waitTicks(5).run(mc -> {
            double x = name.equals("button") ? button(mc).getX() + 5 : left(mc) + mc.player.containerMenu.getSlot(1).x + 8;
            double y = name.equals("button") ? button(mc).getY() + 5 : top(mc) + mc.player.containerMenu.getSlot(1).y + 8;
            var event = new MouseButtonEvent(x, y, new MouseButtonInfo(name.equals("button") ? com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT : MIDDLE, 0));
            mc.gui.screen().mouseClicked(event, false);
            mc.gui.screen().mouseReleased(event);
        }).waitTicks(40).run(mc -> ExtraScenes.point(mc, left(mc) + 88, top(mc) + 8)).waitTicks(10).capture(shot + "-2-after", 1).waitTicks(4);

        check(s, name + ": every special slot keeps its item", server -> special(menu(server)), () -> special);
        check(s, name + ": no gadget, lantern or tool in the storage", server -> {
            List<String> strays = new ArrayList<>();
            for (int i = 0; i < menu(server).getRowCount() * 9; i++) {
                ItemStack stack = menu(server).getSlot(i).getItem();
                if (stack.is(Gadgets.TAG) || stack.is(Items.LANTERN) || stack.is(Items.IRON_PICKAXE)) strays.add(i + " " + one(stack));
            }
            return strays.toString();
        }, () -> "[]");
        check(s, name + ": nothing lost or copied", SortScene::totals, () -> totals);
        check(s, name + ": the cursor is empty", server -> one(menu(server).getCarried()), () -> "-");
        s.check("sort: " + name + ": the client's cursor is empty", mc -> mc.player.containerMenu.getCarried().isEmpty() ? null : one(mc.player.containerMenu.getCarried()));
        check(s, name + ": the storage was sorted", server -> {
            int stacks = 0, dirt = 0;
            for (int i = 0; i < menu(server).getRowCount() * 9; i++) {
                ItemStack stack = menu(server).getSlot(i).getItem();
                if (!stack.is(Items.DIRT)) continue;
                stacks++;
                dirt += stack.getCount();
            }
            return stacks + " stack of " + dirt + " dirt";
        }, () -> "1 stack of 30 dirt");
        if (big) check(s, name + ": the big stack stays whole", server -> {
            int most = 0;
            for (int i = 0; i < menu(server).getRowCount() * 9; i++) if (menu(server).getSlot(i).getItem().is(Items.OAK_PLANKS)) most = Math.max(most, menu(server).getSlot(i).getItem().getCount());
            return most;
        }, () -> "256");
    }

    private static void check(Script s, String name, Function<MinecraftServer, Object> actual, java.util.function.Supplier<String> expected) {
        s.server(server -> result = String.valueOf(actual.apply(server))).check("sort: " + name, mc -> result.equals(expected.get()) ? null : result + ", not " + expected.get());
    }

    private static BagMenu menu(MinecraftServer server) {
        return (BagMenu) Scenarios.sp(server).containerMenu;
    }

    private static String one(ItemStack stack) {
        return stack.isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + "x" + stack.getCount();
    }

    /** Lantern, gadgets, tool and crafting grid, slot by slot. */
    private static String special(BagMenu menu) {
        now = "lantern " + one(menu.getSlot(menu.lanternIndex()).getItem()) + " gadgets";
        for (int i = 0; i < menu.gadgetSlots(); i++) now += " " + one(menu.getSlot(menu.gadgetIndex() + i).getItem());
        now += " tool " + one(menu.getSlot(menu.toolIndex()).getItem()) + " grid";
        for (int i = 1; i <= 9; i++) now += " " + one(menu.getSlot(menu.craftIndex() + i).getItem());
        return now;
    }

    /** Everything in the bag's slots, the inventory, on the cursor and on the ground; the crafting result is not there yet. */
    private static String totals(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        BagMenu menu = menu(server);
        Map<String, Integer> all = new TreeMap<>();
        List<ItemStack> stacks = new ArrayList<>();
        for (var slot : menu.slots) if (slot.index != menu.craftIndex()) stacks.add(slot.getItem());
        stacks.add(menu.getCarried());
        server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(e -> stacks.add(e.getItem()));
        for (ItemStack stack : stacks) if (!stack.isEmpty()) all.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stack.getCount(), Integer::sum);
        return all.toString();
    }

    private static AbstractWidget button(Minecraft mc) {
        for (var child : mc.gui.screen().children()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents text
                && text.getKey().equals("tidypockets.button.sort")) return widget;
        }
        throw new IllegalStateException("Tidy Pockets put no sort button on the screen");
    }

    private static int left(Minecraft mc) {
        return (int) ExtraScenes.field(mc.gui.screen(), AbstractContainerScreen.class, "leftPos");
    }

    private static int top(Minecraft mc) {
        return (int) ExtraScenes.field(mc.gui.screen(), AbstractContainerScreen.class, "topPos");
    }
}
