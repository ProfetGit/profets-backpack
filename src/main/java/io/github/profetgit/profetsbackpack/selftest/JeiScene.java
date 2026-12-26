package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Comp;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.platform.compat.JeiCompat;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

    private static Map<String, ItemStack> wanted() {
        Map<String, ItemStack> all = new LinkedHashMap<>();
        for (Tier tier : Tier.values()) all.put(tier.name().toLowerCase(java.util.Locale.ROOT), new ItemStack(Bags.item(tier)));
        for (Tier tier : Tier.values()) {
            ItemStack dyed = new ItemStack(Bags.item(tier));
            Bags.COLOR.set(dyed, DyeColor.RED);
            all.put("red_" + tier.name().toLowerCase(java.util.Locale.ROOT), dyed);
        }
        for (var gadget : List.of(Gadgets.MAGNET, Gadgets.REFILL, Gadgets.BEDROLL, Gadgets.SNACK, Gadgets.CRAFTING, Gadgets.POCKETS, Gadgets.VOID))
            all.put(new ItemStack(gadget).getItem().toString().replace("profets_backpack:", ""), new ItemStack(gadget));
        return all;
    }

    /** Recipes JEI shows that make this (OUTPUT) or use it (INPUT), per category. */
    private static Map<String, Long> recipes(RecipeIngredientRole role, ItemStack stack) {
        var focus = JeiCompat.runtime.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack);
        var manager = JeiCompat.runtime.getRecipeManager();
        Map<String, Long> found = new LinkedHashMap<>();
        manager.createRecipeCategoryLookup().limitFocus(List.of(focus)).get().forEach(category -> {
            var type = category.getRecipeType();
            long n = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().count();
            if (n > 0) found.put(type.getUid().toString(), n);
        });
        return found;
    }

    private static long total(Map<String, Long> found) {
        return found.values().stream().mapToLong(Long::longValue).sum();
    }

    private static boolean listed(ItemStack stack) {
        return JeiCompat.runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).stream().anyMatch(other -> other.getItem() == stack.getItem());
    }

    private static void lookups(Script s) {
        for (String name : List.of("leather", "iron", "netherite", "red_leather", "red_iron", "red_netherite", "magnet", "refill", "bedroll", "snack", "crafting", "pockets", "void")) {
            s.run(mc -> {
                ItemStack stack = wanted().get(name);
                var focus = JeiCompat.runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
                JeiCompat.runtime.getRecipesGui().show(focus);
            }).waitTicks(8).capture("jei-look-" + name, 1).waitTicks(3)
                .check("jei: " + name + " is listed and has a recipe", mc -> {
                    ItemStack stack = wanted().get(name);
                    Map<String, Long> made = recipes(RecipeIngredientRole.OUTPUT, stack);
                    String seen = "listed " + listed(stack) + ", recipes " + made + ", uses " + recipes(RecipeIngredientRole.INPUT, stack);
                    ProfetsBackpack.LOG.info("jei lookup {}: {}", name, seen);
                    return listed(stack) && total(made) == 1 ? null : seen;
                });
        }
        s.check("jei: the iron upgrade shows a bag and all 8 ingots", mc -> {
            var focus = JeiCompat.runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, wanted().get("iron"));
            var recipe = JeiCompat.runtime.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get().findFirst().orElseThrow();
//? if >=26.1 {
            int slots = ((net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay) recipe.value().display().get(0)).ingredients().size();
//?} else if >=1.21 {
/*            int slots = recipe.value().getIngredients().size();
*///?} else {
/*            int slots = recipe.getIngredients().size();
*///?}
            return slots == 9 ? null : "slots " + slots;
        });
        s.check("jei: every dye of a bag has its recipe", mc -> {
            List<String> missing = new ArrayList<>();
            for (Tier tier : Tier.values()) {
//? if <26.1 {
/*                if (tier != Tier.LEATHER) continue;
*///?}
                for (DyeColor color : DyeColor.values()) {
                    ItemStack dyed = new ItemStack(Bags.item(tier));
                    Bags.COLOR.set(dyed, color);
                    long n = total(recipes(RecipeIngredientRole.OUTPUT, dyed));
                    if (n != 1) missing.add(tier + " " + color.getName() + " " + n);
                }
            }
            return missing.isEmpty() ? null : missing.toString();
        }).check("jei: each bag, plain or red, shows what it is used for, once each", mc -> {
            List<String> wrong = new ArrayList<>();
            for (String name : List.of("leather", "iron", "netherite", "red_leather", "red_iron", "red_netherite")) {
                String seen = uses(wanted().get(name));
                ProfetsBackpack.LOG.info("jei uses {}: {}", name, seen);
                String expected = name.endsWith("leather") ? "crafting 17 smithing 0" : name.endsWith("iron") ? "crafting 16 smithing 1" : "crafting 16 smithing 0";
                if (!seen.equals(expected)) wrong.add(name + ": " + seen);
            }
            return wrong.isEmpty() ? null : wrong.toString();
        });
//? if <1.21 {
/*        s.run(mc -> mc.level.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals(ProfetsBackpack.ID))
            .map(r -> r.getId().getPath() + " " + r.getClass().getSimpleName() + " " + r.getType()).sorted().forEach(line -> ProfetsBackpack.LOG.info("jei client recipe {}", line)));
*///?}
    }

    /** How many crafting and smithing recipes use this, and whether any is listed twice. */
    private static String uses(ItemStack stack) {
        var focus = JeiCompat.runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack);
        var manager = JeiCompat.runtime.getRecipeManager();
        List<?> crafting = manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get().toList();
        List<?> smithing = manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.SMITHING).limitFocus(List.of(focus)).get().toList();
        long twice = crafting.size() - crafting.stream().distinct().count() + smithing.size() - smithing.stream().distinct().count();
        return "crafting " + crafting.size() + " smithing " + smithing.size() + (twice > 0 ? " twice " + twice : "");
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
        return all + "makes " + menu.getSlot(menu.craftIndex()).getItem().is(Items.CRAFTING_TABLE) + " planks " + planks;
    }

    static void jei(Script s, Consumer<Script> openKey) {
        s.run(mc -> {
            mc.options.guiScale().set(2);
            mc.resizeGui();
        }).until("JEI to start", 600, mc -> JeiCompat.runtime != null).server(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            p.getInventory().clearContent();
            p.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 10));
            ItemStack bag = new ItemStack(Bags.item(Tier.NETHERITE));
            Bags.GADGETS.set(bag, List.of(new ItemStack(Gadgets.CRAFTING), new ItemStack(Gadgets.POCKETS), new ItemStack(Gadgets.MAGNET)));
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.OAK_PLANKS, 64)));
            Bags.EXTRA.set(bag, List.of(192));
            Bags.put(p, bag);
        }).waitTicks(10);
        openKey.accept(s);
        lookups(s);
        s.run(mc -> mc.player.closeContainer()).waitTicks(5);
        openKey.accept(s);
        s.waitTicks(10).capture("jei-bag", 1).waitTicks(4)
            .run(JeiScene::show).waitTicks(10).capture("jei-recipe", 1).waitTicks(4)
            .run(mc -> plus(mc, false)).waitTicks(10)
            .check("jei: a click fills in one set", mc -> grid(mc).equals("1 1 0 1 1 0 0 0 0 makes true planks 266") ? null : result + ": " + grid(mc))
            .run(JeiScene::show).waitTicks(10)
            .run(mc -> plus(mc, true)).waitTicks(10)
            .check("jei: shift-click fills in full stacks, from the bag and the inventory, and loses nothing", mc -> grid(mc).equals("64 64 0 64 64 0 0 0 0 makes true planks 266") ? null : result + ": " + grid(mc))
            .capture("jei-filled", 1).waitTicks(4)
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .server(server -> {
                ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                int n = 0;
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Items.OAK_PLANKS)) n += p.getInventory().getItem(i).getCount();
                n += Comp.filled(Bags.CONTENTS, Bags.worn(p)).stream().mapToInt(ItemStack::getCount).sum();
                List<Integer> extra = Bags.EXTRA.get(Bags.worn(p));
                if (extra != null) for (int more : extra) n += more;
                result = String.valueOf(n);
            }).check("jei: all planks are back after closing", mc -> result.equals("266") ? null : result);
    }
}
