package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.JeiCompat;
import java.lang.reflect.Field;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** Just Enough Items' plus button with the bag's crafting grid. Run with --addon jei. */
final class JeiScene {
    private JeiScene() {}

    private static String result = "";

    private static Object read(Object owner, String type) {
        try {
            for (Class<?> c = owner.getClass(); c != null; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    f.setAccessible(true);
                    Object value = f.get(owner);
                    if (value != null && value.getClass().getSimpleName().equals(type)) return value;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return null;
    }

    private static void show(Minecraft mc) {
        var focus = JeiCompat.runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(Items.CRAFTING_TABLE));
        JeiCompat.runtime.getRecipesGui().show(focus);
    }

    /** What the plus button runs when it is pressed, with or without shift. */
    private static void plus(Minecraft mc, boolean shift) {
        try {
            Object layouts = read(mc.gui.screen(), "RecipeGuiLayouts");
            Field f = layouts.getClass().getDeclaredField("recipeLayoutsWithButtons");
            f.setAccessible(true);
            Object layout = ((List<?>) f.get(layouts)).get(0);
            Object button = read(layout, "RecipeTransferButtonController");
            if (button == null) for (Field g : layout.getClass().getDeclaredFields()) {
                g.setAccessible(true);
                if (g.get(layout) != null && (button = read(g.get(layout), "RecipeTransferButtonController")) != null) break;
            }
            result = String.valueOf(button.getClass().getMethod("transferRecipe", boolean.class, boolean.class).invoke(button, shift, false));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String grid(Minecraft mc) {
        BagMenu menu = (BagMenu) mc.player.containerMenu;
        StringBuilder all = new StringBuilder();
        for (int i = 1; i <= 9; i++) all.append(menu.getSlot(menu.craftIndex() + i).getItem().getCount()).append(' ');
        int planks = 0;
        for (var slot : menu.slots) if (slot.getItem().is(Items.OAK_PLANKS)) planks += slot.getItem().getCount();
        return all + "makes " + menu.getSlot(menu.craftIndex()).getItem().getItem() + " planks " + planks;
    }

    static void jei(Script s) {
        s.run(mc -> {
            mc.options.guiScale().set(2);
            mc.resizeGui();
        }).until("JEI to start", 600, mc -> JeiCompat.runtime != null).server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.getInventory().clearContent();
            p.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 10));
            ItemStack bag = new ItemStack(Bags.item(Tier.NETHERITE));
            bag.set(Bags.GADGETS, ItemContainerContents.fromItems(List.of(new ItemStack(Gadgets.CRAFTING), new ItemStack(Gadgets.POCKETS), new ItemStack(Gadgets.MAGNET))));
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.OAK_PLANKS, 64))));
            bag.set(Bags.EXTRA, List.of(192));
            p.setAttached(Bags.BACK, bag);
        }).waitTicks(10);
        Scenarios.openKey(s);
        s.waitTicks(10).capture("jei-bag", 1).waitTicks(4)
            .run(JeiScene::show).waitTicks(10).capture("jei-recipe", 1).waitTicks(4)
            .run(mc -> plus(mc, false)).waitTicks(10)
            .check("jei: a click fills in one set", mc -> grid(mc).equals("1 1 0 1 1 0 0 0 0 makes minecraft:crafting_table planks 266") ? null : result + ": " + grid(mc))
            .run(JeiScene::show).waitTicks(10)
            .run(mc -> plus(mc, true)).waitTicks(10)
            .check("jei: shift-click fills in full stacks, from the bag and the inventory, and loses nothing", mc -> grid(mc).equals("64 64 0 64 64 0 0 0 0 makes minecraft:crafting_table planks 266") ? null : result + ": " + grid(mc))
            .capture("jei-filled", 1).waitTicks(4)
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                int n = 0;
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Items.OAK_PLANKS)) n += p.getInventory().getItem(i).getCount();
                n += Bags.worn(p).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().mapToInt(ItemStack::getCount).sum();
                List<Integer> extra = Bags.worn(p).get(Bags.EXTRA);
                if (extra != null) for (int more : extra) n += more;
                result = String.valueOf(n);
            }).check("jei: all planks are back after closing", mc -> result.equals("266") ? null : result);
    }
}
