package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.MagnetPayload;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Scenes for the gadget slots, the magnet and the refill. */
final class GadgetScenes {
    private GadgetScenes() {}

    private static String result = "";

    private static ItemStack bag(Tier tier, Item... gadgets) {
        ItemStack bag = new ItemStack(Bags.item(tier));
        List<ItemStack> list = new ArrayList<>();
        for (Item gadget : gadgets) list.add(new ItemStack(gadget));
        Bags.GADGETS.set(bag, list);
        return bag;
    }

    private static void clean(MinecraftServer server) {
        ServerLevel level = server.overworld();
        ServerPlayer p = Scenarios.sp(server);
        p.closeContainer();
        Bags.put(p, ItemStack.EMPTY);
        p.getInventory().clearContent();
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(ItemEntity::discard);
        Scenarios.command(server, "time set noon");
        Scenarios.command(server, "fill -10 " + (Scenarios.ground - 1) + " -10 10 " + (Scenarios.ground - 1) + " 10 minecraft:stone");
        Scenarios.command(server, "fill -10 " + Scenarios.ground + " -10 10 " + (Scenarios.ground + 6) + " 10 minecraft:air");
        Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 20");
    }

    private static ItemEntity spawn(MinecraftServer server, Item item, int count, double x, double z) {
        ItemEntity entity = new ItemEntity(server.overworld(), x, Scenarios.sp(server).getY() + 0.25, z, new ItemStack(item, count));
        entity.setDeltaMovement(0, 0, 0);
        server.overworld().addFreshEntity(entity);
        return entity;
    }

    private static int inInventory(ServerPlayer p, Item item) {
        int n = 0;
        Inventory inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(item)) n += inventory.getItem(i).getCount();
        return n;
    }

    private static int inBag(ServerPlayer p, Item item) {
        int[] n = {0};
        Bags.worn(p).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
            .filter(stack -> stack.is(item)).forEach(stack -> n[0] += stack.getCount());
        return n[0];
    }

    private static int onGround(MinecraftServer server, Item item) {
        ServerPlayer p = Scenarios.sp(server);
        return server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(32)).stream()
            .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void toggle(Script s, boolean expectOn) {
        Scenarios.openKey(s);
        s.check("bag screen shows the magnet switch " + (expectOn ? "off" : "on"), mc ->
                mc.player.containerMenu instanceof BagMenu menu && menu.magnetOn() != expectOn ? null : "menu or switch state wrong")
            .run(mc -> io.github.profetgit.profetsbackpack.platform.Platform.get().toServer(new MagnetPayload())).waitTicks(10)
            .check("magnet switch " + (expectOn ? "on" : "off") + " on the screen and on the stack", mc ->
                mc.player.containerMenu instanceof BagMenu menu && menu.magnetOn() == expectOn
                    && Gadgets.magnetOn(Bags.worn(mc.player)) == expectOn ? null : "screen/stack not " + expectOn)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
    }

    private static void full(ServerPlayer p) {
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
    }

    /** No magnet: what you walk over goes into the worn bag once the inventory is full. */
    static void overflow(Script s) {
        s.server(server -> {
            clean(server);
            ServerPlayer p = Scenarios.sp(server);
            Bags.put(p, bag(Tier.LEATHER));
            full(p);
            p.getInventory().setItem(5, new ItemStack(Items.APPLE, 62));
            spawn(server, Items.APPLE, 5, 0.5, 0.5);
            spawn(server, Items.SHULKER_BOX, 1, 0.5, 0.5);
            spawn(server, Items.EMERALD, 2, 4.5, 0.5);
        }).waitTicks(20)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                result = inInventory(p, Items.APPLE) + "/" + inBag(p, Items.APPLE) + "/" + onGround(server, Items.APPLE)
                    + " box " + onGround(server, Items.SHULKER_BOX) + " far " + onGround(server, Items.EMERALD);
            })
            .check("overflow: the inventory fills first, the rest goes into the bag, a refused or far item stays", mc -> result.equals("64/3/0 box 1 far 2") ? null : result)
            .check("overflow: your own game sees the bag's new content", mc -> {
                int n = Bags.worn(mc.player).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().mapToInt(ItemStack::getCount).sum();
                return n == 3 ? null : "client sees " + n;
            });
        Scenarios.openKey(s);
        s.server(server -> spawn(server, Items.GOLD_INGOT, 4, 0.5, 0.5)).waitTicks(20)
            .server(server -> result = inBag(Scenarios.sp(server), Items.GOLD_INGOT) + "/" + onGround(server, Items.GOLD_INGOT))
            .check("overflow: waits while the bag is open", mc -> mc.player.containerMenu instanceof BagMenu && result.equals("0/4") ? null : result)
            .run(mc -> mc.player.closeContainer()).waitTicks(20)
            .server(server -> result = inBag(Scenarios.sp(server), Items.GOLD_INGOT) + "/" + onGround(server, Items.GOLD_INGOT))
            .check("overflow: and goes in once it is shut", mc -> result.equals("4/0") ? null : result)
            .server(server -> spawn(server, Items.COBBLESTONE, 64, 0.5, 0.5))
            .server(server -> { for (int i = 0; i < 9; i++) spawn(server, Items.STICK, 64, 0.5, 0.5); }).waitTicks(40)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                result = (inBag(p, Items.STICK) + inBag(p, Items.COBBLESTONE)) + "/" + (onGround(server, Items.STICK) + onGround(server, Items.COBBLESTONE));
            })
            .check("overflow: a full bag leaves the rest lying, nothing lost", mc -> result.equals("448/192") ? null : result)
            .server(GadgetScenes::clean);
    }

    private static void oneBackpack(boolean on) {
        Config.use(new Config.Shared(1, 3, 6, 4, List.of(), List.of(), on));
    }

    private static ItemStack filled(Item item, ItemStack content) {
        ItemStack bag = new ItemStack(item);
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(content)));
        return bag;
    }

    /** Where every bag is: worn, inventory, cursor, ground, and the emeralds and diamonds inside them all. */
    private static String bags(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        List<ItemStack> all = new ArrayList<>();
        int inventory = 0, ground = 0, emeralds = 0, diamonds = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (!Bags.isBag(stack)) continue;
            inventory++;
            all.add(stack);
        }
        for (ItemEntity e : server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(32))) {
            if (!Bags.isBag(e.getItem())) continue;
            ground++;
            all.add(e.getItem());
        }
        ItemStack worn = Bags.worn(p), cursor = p.containerMenu.getCarried();
        all.add(worn);
        all.add(cursor);
        for (ItemStack bag : all) {
            for (ItemStack in : bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList()) {
                if (in.is(Items.EMERALD)) emeralds += in.getCount();
                if (in.is(Items.DIAMOND)) diamonds += in.getCount();
            }
        }
        return "worn " + (Bags.isBag(worn) ? 1 : 0) + " inv " + inventory + " cursor " + (Bags.isBag(cursor) ? 1 : 0) + " ground " + ground
            + " e" + emeralds + " d" + diamonds;
    }

    private static void expect(Script s, String name, String wanted) {
        s.server(server -> result = bags(server)).check("onebag: " + name, mc -> result.equals(wanted) ? null : result + ", wanted " + wanted);
    }

    private static void useBlock(Script s, int x, int up, int z) {
        s.run(mc -> {
            BlockPos pos = new BlockPos(x, Scenarios.ground + up, z);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
        }).waitTicks(10);
    }

    private static void sneakUse(Script s, int up) {
        s.run(mc -> mc.options.keyShift.setDown(false)).waitTicks(8).run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8);
        useBlock(s, 0, up, 1);
        s.run(mc -> mc.options.keyShift.setDown(false)).waitTicks(8);
    }

    private static void slotClick(Script s, int slot, ContainerInput input) {
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, input, mc.player)).waitTicks(5);
    }

    /** The server option that lets a player have one backpack only. */
    static void onebag(Script s) {
        s.server(server -> {
            clean(server);
            oneBackpack(true);
            Bags.put(Scenarios.sp(server), filled(Bags.item(Tier.LEATHER), new ItemStack(Items.DIAMOND)));
        }).waitTicks(5)
            .server(server -> Scenarios.sp(server).getInventory().setItem(9, filled(Bags.item(Tier.LEATHER), new ItemStack(Items.EMERALD, 3))))
            .waitTicks(10);
        expect(s, "a second bag given to you lands on the ground with its things", "worn 1 inv 0 cursor 0 ground 1 e3 d1");
        s.waitTicks(60);
        expect(s, "walking over it does not pick it up", "worn 1 inv 0 cursor 0 ground 1 e3 d1");
        s.server(server -> Scenarios.sp(server).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Bags.item(Tier.IRON)))).waitTicks(10);
        expect(s, "nor does the other hand hold one", "worn 1 inv 0 cursor 0 ground 2 e3 d1");

        s.server(server -> {
            clean(server);
            Scenarios.sp(server).getInventory().setItem(9, filled(Bags.item(Tier.LEATHER), new ItemStack(Items.DIAMOND)));
            ItemEntity loose = new ItemEntity(server.overworld(), 0.5, Scenarios.ground + 0.25, 0.5, filled(Bags.item(Tier.LEATHER), new ItemStack(Items.EMERALD, 3)));
            loose.setDeltaMovement(0, 0, 0);
            server.overworld().addFreshEntity(loose);
        }).waitTicks(40);
        expect(s, "a bag in the inventory, not worn, refuses a loose one too", "worn 0 inv 1 cursor 0 ground 1 e3 d1");

        s.server(server -> {
            clean(server);
            Bags.put(Scenarios.sp(server), new ItemStack(Bags.item(Tier.NETHERITE)));
            ItemStack magnet = bag(Tier.NETHERITE, Gadgets.MAGNET);
            Bags.put(Scenarios.sp(server), magnet);
            spawn(server, Bags.item(Tier.LEATHER), 1, 4.5, 0.5);
        }).waitTicks(40)
            .server(server -> result = String.valueOf(server.overworld().getEntitiesOfClass(ItemEntity.class, Scenarios.sp(server).getBoundingBox().inflate(32)).stream()
                .anyMatch(e -> Bags.isBag(e.getItem()) && e.getX() > 3)))
            .check("onebag: the magnet leaves a second bag lying", mc -> result.equals("true") ? null : "it was pulled");

        BlockPos[] chest = new BlockPos[1];
        s.server(server -> {
            clean(server);
            Bags.put(Scenarios.sp(server), filled(Bags.item(Tier.LEATHER), new ItemStack(Items.DIAMOND)));
            chest[0] = new BlockPos(0, Scenarios.ground, 2);
            Scenarios.command(server, "setblock 0 " + Scenarios.ground + " 2 minecraft:chest");
            var box = (net.minecraft.world.Container) server.overworld().getBlockEntity(chest[0]);
            box.setItem(0, filled(Bags.item(Tier.LEATHER), new ItemStack(Items.EMERALD, 3)));
            box.setItem(1, filled(Bags.item(Tier.IRON), new ItemStack(Items.EMERALD, 2)));
        }).waitTicks(10);
        useBlock(s, 0, 0, 2);
        slotClick(s, 0, ContainerInput.QUICK_MOVE);
        expect(s, "shift-click from a chest puts the second bag at your feet", "worn 1 inv 0 cursor 0 ground 1 e3 d1");
        slotClick(s, 1, ContainerInput.PICKUP);
        expect(s, "one on the cursor falls too", "worn 1 inv 0 cursor 0 ground 2 e5 d1");
        s.check("onebag: your own cursor is empty", mc -> mc.player.containerMenu.getCarried().isEmpty() ? null : "ghost " + mc.player.containerMenu.getCarried());
        s.run(mc -> mc.player.closeContainer()).waitTicks(5);

        s.server(server -> {
            clean(server);
            Bags.put(Scenarios.sp(server), filled(Bags.item(Tier.LEATHER), new ItemStack(Items.DIAMOND)));
        }).waitTicks(10);
        sneakUse(s, -1);
        s.server(server -> Scenarios.sp(server).getInventory().setItem(9, new ItemStack(Bags.item(Tier.LEATHER)))).waitTicks(12);
        sneakUse(s, 0);
        s.server(server -> result = bags(server) + " " + (server.overworld().getBlockEntity(new BlockPos(0, Scenarios.ground, 1)) instanceof BagBlockEntity))
            .check("onebag: a set-down bag stays down while you have one", mc -> result.equals("worn 0 inv 1 cursor 0 ground 0 e0 d0 true") ? null : result)
            .server(server -> Scenarios.sp(server).getInventory().clearContent()).waitTicks(12);
        sneakUse(s, 0);
        expect(s, "and comes up once you have none", "worn 1 inv 0 cursor 0 ground 0 e0 d1");

        s.server(server -> {
            clean(server);
            Scenarios.command(server, "setblock 0 " + Scenarios.ground + " 2 minecraft:crafting_table");
        }).waitTicks(10);
        useBlock(s, 0, 0, 2);
        s.server(server -> {
            var menu = Scenarios.sp(server).containerMenu;
            menu.getSlot(1).set(filled(Bags.item(Tier.LEATHER), new ItemStack(Items.DIAMOND)));
            for (int i = 2; i <= 9; i++) menu.getSlot(i).set(new ItemStack(Items.IRON_INGOT));
            menu.broadcastChanges();
        }).waitTicks(10);
        slotClick(s, 0, ContainerInput.QUICK_MOVE);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            result = bags(server) + " iron " + inInventory(p, Bags.item(Tier.IRON));
        }).check("onebag: the iron upgrade works with one bag, by shift-click", mc -> result.equals("worn 0 inv 1 cursor 0 ground 0 e0 d1 iron 1") ? null : result)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);

        s.server(server -> {
            clean(server);
            Scenarios.command(server, "gamemode creative @p");
            Bags.put(Scenarios.sp(server), new ItemStack(Bags.item(Tier.LEATHER)));
            Scenarios.sp(server).getInventory().setItem(9, new ItemStack(Bags.item(Tier.LEATHER)));
        }).waitTicks(10);
        expect(s, "creative may have more", "worn 1 inv 1 cursor 0 ground 0 e0 d0");

        s.server(server -> {
            Scenarios.command(server, "gamemode survival @p");
            clean(server);
            oneBackpack(false);
            Bags.put(Scenarios.sp(server), filled(Bags.item(Tier.LEATHER), new ItemStack(Items.DIAMOND)));
            Scenarios.sp(server).getInventory().setItem(9, filled(Bags.item(Tier.LEATHER), new ItemStack(Items.EMERALD, 3)));
            spawn(server, Bags.item(Tier.LEATHER), 1, 0.5, 0.5);
        }).waitTicks(40);
        expect(s, "off: every bag stays and is picked up", "worn 1 inv 2 cursor 0 ground 0 e3 d1");
        s.server(server -> {
            clean(server);
            Config.load();
        });
    }

    private static void food(MinecraftServer server, int hunger, ItemStack... things) {
        ServerPlayer p = Scenarios.sp(server);
        ItemStack bag = bag(Tier.IRON, Gadgets.SNACK);
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(things)));
        Bags.put(p, bag);
        p.getFoodData().setFoodLevel(hunger);
        p.getFoodData().setSaturation(5);
    }

    private static String fed(MinecraftServer server, Item... kinds) {
        ServerPlayer p = Scenarios.sp(server);
        StringBuilder out = new StringBuilder().append(p.getFoodData().getFoodLevel());
        for (Item kind : kinds) out.append('/').append(inBag(p, kind));
        return out.toString();
    }

    /** Hungry with food in the bag: eaten without waste, treats and harmful food left alone. */
    static void snack(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.command(server, "difficulty easy");
            food(server, 14, new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ROTTEN_FLESH, 3), new ItemStack(Items.COOKED_BEEF, 2), new ItemStack(Items.BREAD, 4));
        }).waitTicks(70)
            .server(server -> result = fed(server, Items.GOLDEN_APPLE, Items.ROTTEN_FLESH, Items.COOKED_BEEF, Items.BREAD))
            .check("snack: eats what fits, wastes nothing, leaves treats and bad food", mc -> result.equals("19/1/3/2/3") ? null : result)
            .server(server -> food(server, 5, new ItemStack(Items.MUSHROOM_STEW), new ItemStack(Items.ROTTEN_FLESH))).waitTicks(40)
            .server(server -> result = fed(server, Items.MUSHROOM_STEW, Items.BOWL, Items.ROTTEN_FLESH))
            .check("snack: the bowl stays in the bag", mc -> result.equals("11/0/1/1") ? null : result)
            .server(server -> food(server, 10, new ItemStack(Items.BREAD, 4)));
        Scenarios.openKey(s);
        s.server(server -> {
            food(server, 10, new ItemStack(Items.BREAD, 4));
            ServerPlayer p = Scenarios.sp(server);
            p.closeContainer();
            p.getInventory().setItem(0, new ItemStack(Gadgets.SNACK));
            result = String.valueOf(server.getRecipeManager().byKey(ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, io.github.profetgit.profetsbackpack.ProfetsBackpack.id("snack"))).isPresent());
        }).check("snack: it can be crafted", mc -> result.equals("true") ? null : "no recipe");
        s.waitTicks(80);
        Scenarios.openKey(s);
        s.waitTicks(10).capture("snack-screen", 1).waitTicks(5)
            .server(server -> result = fed(server, Items.BREAD))
            .check("snack: ten missing is two breads", mc -> result.equals("20/2") ? null : result)
            .run(mc -> mc.player.closeContainer()).server(GadgetScenes::clean);
    }

    static void magnet(Script s) {
        s.server(server -> {
            clean(server);
            Bags.put(Scenarios.sp(server), bag(Tier.NETHERITE, Gadgets.MAGNET));
        }).waitTicks(20)
            .server(server -> {
                spawn(server, Items.DIAMOND, 3, 4.5, 0.5);
                spawn(server, Items.APPLE, 2, 0.5, 4.5);
            }).waitTicks(100)
            .server(server -> result = inInventory(Scenarios.sp(server), Items.DIAMOND) + "/" + inInventory(Scenarios.sp(server), Items.APPLE))
            .check("magnet: drops 4 blocks away reach the inventory", mc -> result.equals("3/2") ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIRT, 64));
                spawn(server, Items.APPLE, 3, 4.5, 0.5);
            }).waitTicks(100)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                result = inInventory(p, Items.APPLE) + "/" + inBag(p, Items.APPLE) + "/" + onGround(server, Items.APPLE);
            })
            .check("magnet: a full inventory overflows into the bag", mc -> result.equals("0/3/0") ? null : result);
        toggle(s, false);
        s.server(server -> {
            Scenarios.sp(server).getInventory().clearContent();
            spawn(server, Items.EMERALD, 2, 4.5, 0.5);
        }).waitTicks(60)
            .server(server -> result = inInventory(Scenarios.sp(server), Items.EMERALD) + "/" + onGround(server, Items.EMERALD))
            .check("magnet off: nothing moves", mc -> result.equals("0/2") ? null : result);
        toggle(s, true);
        s.waitTicks(100)
            .server(server -> result = inInventory(Scenarios.sp(server), Items.EMERALD) + "/" + onGround(server, Items.EMERALD))
            .check("magnet on again: the drop comes", mc -> result.equals("2/0") ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                p.getInventory().clearContent();
                ItemEntity own = spawn(server, Items.GOLD_INGOT, 1, 3.5, 0.5);
                own.setThrower(p);
                own.setNoPickUpDelay();
            }).waitTicks(60)
            .server(server -> result = inInventory(Scenarios.sp(server), Items.GOLD_INGOT) + "/" + onGround(server, Items.GOLD_INGOT))
            .check("magnet: your own drop stays put", mc -> result.equals("0/1") ? null : result)
            .server(server -> Scenarios.command(server, "tp @p 0.5 ~ 4.0")).waitTicks(80)
            .server(server -> result = inInventory(Scenarios.sp(server), Items.GOLD_INGOT) + "/" + onGround(server, Items.GOLD_INGOT))
            .check("magnet: your own drop comes once you walked away", mc -> result.equals("1/0") ? null : result)
            .server(server -> {
                clean(server);
                Scenarios.command(server, "gamemode spectator @p");
                Bags.put(Scenarios.sp(server), bag(Tier.NETHERITE, Gadgets.MAGNET));
                spawn(server, Items.EMERALD, 1, 2.5, 0.5);
            }).waitTicks(40)
            .server(server -> {
                result = onGround(server, Items.EMERALD) + "/" + inInventory(Scenarios.sp(server), Items.EMERALD);
                Scenarios.command(server, "gamemode survival @p");
            })
            .check("magnet: nothing for a spectator", mc -> result.equals("1/0") ? null : result)
            .server(server -> result = upgrades(server))
            .check("upgrades keep the gadgets", mc -> result.equals("ok") ? null : result)
            .server(server -> {
                clean(server);
                Bags.put(Scenarios.sp(server), bag(Tier.NETHERITE, Gadgets.MAGNET, Gadgets.REFILL));
            }).waitTicks(5);
        Scenarios.kill(s);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            int[] n = {0};
            server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(e -> {
                if (Gadgets.has(e.getItem(), Gadgets.MAGNET) && Gadgets.has(e.getItem(), Gadgets.REFILL)) n[0]++;
            });
            Inventory inventory = p.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (Gadgets.has(stack, Gadgets.MAGNET) && Gadgets.has(stack, Gadgets.REFILL)) n[0]++;
            }
            result = n[0] + "";
        }).check("death drop keeps the gadgets", mc -> result.equals("1") ? null : "dropped bags with both gadgets: " + result);
    }

    private static String upgrades(MinecraftServer server) {
        ServerLevel level = server.overworld();
        List<ItemStack> grid = new ArrayList<>();
        grid.add(bag(Tier.LEATHER, Gadgets.MAGNET));
        for (int i = 0; i < 8; i++) grid.add(new ItemStack(Items.IRON_INGOT));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var iron = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (iron.isEmpty()) return "no iron upgrade recipe matched";
        ItemStack made = iron.get().value().assemble(input);
        if (!made.is(Bags.item(Tier.IRON)) || !Gadgets.has(made, Gadgets.MAGNET)) return "iron upgrade gave " + made;
        SmithingRecipeInput smith = new SmithingRecipeInput(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), made, new ItemStack(Items.NETHERITE_INGOT));
        var netherite = server.getRecipeManager().getRecipeFor(RecipeType.SMITHING, smith, level);
        if (netherite.isEmpty()) return "no netherite recipe matched";
        ItemStack top = netherite.get().value().assemble(smith);
        if (!top.is(Bags.item(Tier.NETHERITE)) || !Gadgets.has(top, Gadgets.MAGNET)) return "netherite upgrade gave " + top;
        return "ok";
    }

    private static void stock(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        ItemStack bag = bag(Tier.NETHERITE, Gadgets.REFILL);
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE, 64))));
        Bags.put(p, bag);
    }

    private static String report(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        return p.getInventory().getItem(0).getCount() + "/" + p.getOffhandItem().getCount() + "/" + inBag(p, Items.COBBLESTONE);
    }

    static void refill(Script s) {
        s.server(server -> {
            clean(server);
            stock(server);
            ServerPlayer p = Scenarios.sp(server);
            p.getInventory().setSelectedSlot(0);
            p.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 3));
        }).waitTicks(10)
            .server(server -> Scenarios.sp(server).getInventory().getItem(0).shrink(1)).waitTicks(6)
            .server(server -> Scenarios.sp(server).getInventory().getItem(0).shrink(1)).waitTicks(6)
            .server(server -> result = report(server))
            .check("refill: nothing while a stack is left", mc -> result.equals("1/0/64") ? null : result)
            .server(server -> Scenarios.sp(server).getInventory().getItem(0).shrink(1)).waitTicks(10)
            .server(server -> result = report(server))
            .check("refill: the used-up stack is refilled from the bag", mc -> result.equals("64/0/0") ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                stock(server);
                p.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 1));
                p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }).waitTicks(6)
            .server(server -> Scenarios.sp(server).drop(false)).waitTicks(10)
            .server(server -> result = report(server))
            .check("refill: dropping the stack does not refill", mc -> result.equals("0/0/64") ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(16)).forEach(ItemEntity::discard);
                p.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 2));
            }).waitTicks(6)
            .server(server -> {
                Inventory inventory = Scenarios.sp(server).getInventory();
                inventory.setItem(20, inventory.getItem(0));
                inventory.setItem(0, ItemStack.EMPTY);
            }).waitTicks(10)
            .server(server -> result = report(server))
            .check("refill: moving the stack does not refill", mc -> result.equals("0/0/64") ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                p.getInventory().setItem(20, ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.COBBLESTONE, 1));
            }).waitTicks(6)
            .server(server -> Scenarios.sp(server).getOffhandItem().shrink(1)).waitTicks(10)
            .server(server -> result = report(server))
            .check("refill: the off hand is refilled too", mc -> result.equals("0/64/0") ? null : result);
    }
}
