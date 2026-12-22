package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.SwapToolPayload;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** The modpack update: Deep Pockets, the lists, the void, the crafting grid, the tool swap, pipes and the pack maker's settings. */
final class PackScenes {
    private PackScenes() {}

    private static String result = "";

    private static ItemStack bag(Tier tier, Item... gadgets) {
        ItemStack bag = new ItemStack(Bags.item(tier));
        List<ItemStack> list = new ArrayList<>();
        for (Item gadget : gadgets) list.add(new ItemStack(gadget));
        bag.set(Bags.GADGETS, ItemContainerContents.fromItems(list));
        return bag;
    }

    private static void check(Script s, String name, String expected, Function<MinecraftServer, Object> actual) {
        s.server(server -> result = String.valueOf(actual.apply(server))).check("pack: " + name, mc -> result.equals(expected) ? null : result + ", not " + expected);
    }

    private static BagMenu menu(ServerPlayer p) {
        return (BagMenu) p.containerMenu;
    }

    private static void start(Script s, Supplier<ItemStack> bag) {
        s.run(mc -> mc.player.closeContainer()).waitTicks(4).server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.getInventory().clearContent();
            server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(ItemEntity::discard);
            Scenarios.command(server, "fill -10 " + (Scenarios.ground - 1) + " -10 10 " + (Scenarios.ground - 1) + " 10 minecraft:stone");
            Scenarios.command(server, "fill -10 " + Scenarios.ground + " -10 10 " + (Scenarios.ground + 6) + " 10 minecraft:air");
            Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 20");
            if (bag.get() == null) p.removeAttached(Bags.BACK);
            else p.setAttached(Bags.BACK, bag.get());
        }).waitTicks(10);
    }

    private static void click(Script s, int slot, int button, ContainerInput input) {
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, input, mc.player)).waitTicks(3);
    }

    /** Menu index of a place in the player's own inventory. */
    private static int own(BagMenu menu, int index) {
        for (var slot : menu.slots) if (slot.container instanceof net.minecraft.world.entity.player.Inventory && slot.getContainerSlot() == index) return slot.index;
        throw new IllegalStateException();
    }

    private static void drop(MinecraftServer server, Item item, int count, double x) {
        ItemEntity entity = new ItemEntity(server.overworld(), x, Scenarios.sp(server).getY() + 0.25, 0.5, new ItemStack(item, count));
        entity.setDeltaMovement(0, 0, 0);
        server.overworld().addFreshEntity(entity);
    }

    private static int carried(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    private static int lying(MinecraftServer server, Item item) {
        return server.overworld().getEntitiesOfClass(ItemEntity.class, Scenarios.sp(server).getBoundingBox().inflate(32), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static List<AbstractWidget> lists(Minecraft mc, boolean ofMagnet) {
        List<AbstractWidget> all = new ArrayList<>();
        for (var child : mc.gui.screen().children()) {
            if (child instanceof AbstractWidget w && w.getClass().getSimpleName().equals("ListButton") && w.isVisible()) all.add(w);
        }
        return ofMagnet ? all.subList(0, 10) : all.subList(all.size() - 9, all.size());
    }

    /** A real mouse click in the middle of a place of a list. */
    private static void press(Script s, boolean ofMagnet, int index) {
        s.run(mc -> {
            AbstractWidget w = lists(mc, ofMagnet).get(index);
            double[] at = ExtraScenes.point(mc, w.getX() + 9, w.getY() + 9);
            var event = new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0));
            mc.gui.screen().mouseClicked(event, false);
            mc.gui.screen().mouseReleased(event);
        }).waitTicks(6);
    }

    static void pack(Script s) {
        s.run(mc -> {
            mc.options.guiScale().set(2);
            mc.resizeGui();
        });
        pockets(s);
        lists(s);
        crafting(s);
        swap(s);
        pipes(s);
        settings(s);
        pictures(s);
    }

    private static void pockets(Script s) {
        start(s, () -> bag(Tier.NETHERITE, Gadgets.POCKETS));
        s.server(server -> {
            for (int i = 0; i < 6; i++) Scenarios.sp(server).getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            Scenarios.sp(server).getInventory().setItem(7, new ItemStack(Items.ENDER_PEARL, 16));
        });
        Scenarios.openKey(s);
        for (int i = 0; i < 6; i++) {
            int at = i;
            s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, at), 0, ContainerInput.QUICK_MOVE, mc.player)).waitTicks(2);
        }
        check(s, "six stacks fill one slot to 256 and the next to 128", "256/128", server -> menu(Scenarios.sp(server)).getSlot(0).getItem().getCount() + "/" + menu(Scenarios.sp(server)).getSlot(1).getItem().getCount());
        s.check("pack: the screen shows the same", mc -> mc.player.containerMenu.getSlot(0).getItem().getCount() == 256 ? null : "" + mc.player.containerMenu.getSlot(0).getItem());
        click(s, 0, 0, ContainerInput.PICKUP);
        check(s, "a click takes one normal stack", "64/192", server -> menu(Scenarios.sp(server)).getCarried().getCount() + "/" + menu(Scenarios.sp(server)).getSlot(0).getItem().getCount());
        click(s, 0, 0, ContainerInput.PICKUP);
        check(s, "and puts it back", "0/256", server -> menu(Scenarios.sp(server)).getCarried().getCount() + "/" + menu(Scenarios.sp(server)).getSlot(0).getItem().getCount());
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, ((BagMenu) mc.player.containerMenu).gadgetIndex(), 0, ContainerInput.PICKUP, mc.player)).waitTicks(3);
        check(s, "Deep Pockets stay in while a stack needs them", "true", server -> menu(Scenarios.sp(server)).getCarried().isEmpty() && !menu(Scenarios.sp(server)).gadget(Gadgets.POCKETS).isEmpty());
        click(s, 0, 0, ContainerInput.SWAP);
        check(s, "a number key takes one stack", "64/192", server -> Scenarios.sp(server).getInventory().getItem(0).getCount() + "/" + menu(Scenarios.sp(server)).getSlot(0).getItem().getCount());
        click(s, 0, 7, ContainerInput.SWAP);
        check(s, "a number key with something else there does nothing", "16/192", server -> Scenarios.sp(server).getInventory().getItem(7).getCount() + "/" + menu(Scenarios.sp(server)).getSlot(0).getItem().getCount());
        click(s, 0, 0, ContainerInput.QUICK_MOVE);
        check(s, "nothing lost or doubled by shift-click", "384", server -> {
            ServerPlayer p = Scenarios.sp(server);
            return carried(p, Items.COBBLESTONE) + menu(p).getSlot(0).getItem().getCount() + menu(p).getSlot(1).getItem().getCount();
        });
        s.run(mc -> mc.player.closeContainer()).waitTicks(5);
        start(s, () -> {
            ItemStack bag = bag(Tier.NETHERITE, Gadgets.POCKETS);
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE, 64))));
            bag.set(Bags.EXTRA, List.of(192));
            return bag;
        });
        check(s, "a big stack survives saving", "true", server -> {
            var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack worn = Bags.worn(Scenarios.sp(server));
            ItemStack back = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, worn).getOrThrow()).getOrThrow();
            return ItemStack.matches(worn, back) && back.get(Bags.EXTRA).equals(List.of(192));
        });
    }

    private static void lists(Script s) {
        start(s, () -> bag(Tier.NETHERITE, Gadgets.MAGNET, Gadgets.VOID));
        s.server(server -> {
            Scenarios.sp(server).getInventory().setItem(0, new ItemStack(Items.DIAMOND));
            Scenarios.sp(server).getInventory().setItem(1, new ItemStack(Items.COBBLESTONE, 60));
        });
        Scenarios.openKey(s);
        s.waitTicks(5).run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 0), 0, ContainerInput.PICKUP, mc.player)).waitTicks(4);
        press(s, true, 0);
        check(s, "clicking the magnet's list with a diamond lists it and keeps the diamond", "true/1", server -> {
            BagMenu menu = menu(Scenarios.sp(server));
            return Gadgets.listed(menu.gadget(Gadgets.MAGNET), new ItemStack(Items.DIAMOND)) + "/" + menu.getCarried().getCount();
        });
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 0), 0, ContainerInput.PICKUP, mc.player)).waitTicks(3)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 1), 0, ContainerInput.PICKUP, mc.player)).waitTicks(3);
        press(s, false, 0);
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 1), 0, ContainerInput.PICKUP, mc.player)).waitTicks(3)
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .server(server -> {
                drop(server, Items.DIAMOND, 2, 4.5);
                drop(server, Items.APPLE, 2, 4.0);
            }).waitTicks(80);
        check(s, "the magnet takes only what is listed", "3/2", server -> carried(Scenarios.sp(server), Items.DIAMOND) + "/" + lying(server, Items.APPLE));
        Scenarios.openKey(s);
        s.waitTicks(5);
        press(s, true, 9);
        s.run(mc -> mc.player.closeContainer()).waitTicks(5).server(server -> drop(server, Items.DIAMOND, 2, 4.5)).waitTicks(80);
        check(s, "turned round it takes all but that", "3/2/2", server -> carried(Scenarios.sp(server), Items.DIAMOND) + "/" + carried(Scenarios.sp(server), Items.APPLE) + "/" + lying(server, Items.DIAMOND));
        s.server(server -> drop(server, Items.COBBLESTONE, 10, 0.5)).waitTicks(30);
        check(s, "the void lets a stack fill up first", "70/0", server -> carried(Scenarios.sp(server), Items.COBBLESTONE) + "/" + lying(server, Items.COBBLESTONE));
        s.server(server -> {
            drop(server, Items.COBBLESTONE, 40, 0.5);
            drop(server, Items.DIRT, 40, 0.5);
        }).waitTicks(30);
        check(s, "then the rest is gone, and only that", "70/0/40", server -> carried(Scenarios.sp(server), Items.COBBLESTONE) + "/" + lying(server, Items.COBBLESTONE) + "/" + carried(Scenarios.sp(server), Items.DIRT));
        Scenarios.openKey(s);
        s.waitTicks(5);
        press(s, false, 0);
        check(s, "an empty hand clears a place", "false", server -> Gadgets.listed(menu(Scenarios.sp(server)).gadget(Gadgets.VOID), new ItemStack(Items.COBBLESTONE)));
    }

    private static void crafting(Script s) {
        start(s, () -> bag(Tier.IRON, Gadgets.CRAFTING));
        s.server(server -> Scenarios.sp(server).getInventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 12)));
        Scenarios.openKey(s);
        s.waitTicks(4).run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 0), 0, ContainerInput.PICKUP, mc.player)).waitTicks(3);
        for (int cell : new int[] {1, 2, 4, 5}) for (int n = 0; n < 2; n++) {
            s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, ((BagMenu) mc.player.containerMenu).craftIndex() + cell, 1, ContainerInput.PICKUP, mc.player)).waitTicks(1);
        }
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 0), 0, ContainerInput.PICKUP, mc.player)).waitTicks(4)
            .check("pack: the grid shows what it makes", mc -> mc.player.containerMenu.getSlot(((BagMenu) mc.player.containerMenu).craftIndex()).getItem().is(Items.CRAFTING_TABLE) ? null : "nothing")
            .capture("pack-crafting", 1).waitTicks(4)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, ((BagMenu) mc.player.containerMenu).craftIndex(), 0, ContainerInput.PICKUP, mc.player)).waitTicks(4);
        check(s, "one click makes one", "1/1", server -> menu(Scenarios.sp(server)).getCarried().getCount() + "/" + menu(Scenarios.sp(server)).getSlot(menu(Scenarios.sp(server)).craftIndex() + 1).getItem().getCount());
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 5), 0, ContainerInput.PICKUP, mc.player)).waitTicks(4)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, ((BagMenu) mc.player.containerMenu).craftIndex(), 0, ContainerInput.QUICK_MOVE, mc.player)).waitTicks(4);
        check(s, "shift-click makes the rest", "2/4", server -> carried(Scenarios.sp(server), Items.CRAFTING_TABLE) + "/" + carried(Scenarios.sp(server), Items.OAK_PLANKS));
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, 0), 0, ContainerInput.PICKUP, mc.player)).waitTicks(3)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, ((BagMenu) mc.player.containerMenu).craftIndex() + 1, 0, ContainerInput.PICKUP, mc.player)).waitTicks(3)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        check(s, "what is left on the grid comes back when it closes", "4/0", server -> carried(Scenarios.sp(server), Items.OAK_PLANKS) + "/" + lying(server, Items.OAK_PLANKS));
    }

    private static void swap(Script s) {
        start(s, () -> bag(Tier.IRON, Gadgets.REFILL));
        s.server(server -> {
            Scenarios.sp(server).getInventory().setSelectedSlot(0);
            Scenarios.sp(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        }).waitTicks(5).run(mc -> ClientPlayNetworking.send(new SwapToolPayload())).waitTicks(8);
        Function<MinecraftServer, Object> both = server -> Scenarios.sp(server).getMainHandItem().getItem() + "/" + Bags.tool(Bags.worn(Scenarios.sp(server))).getItem();
        check(s, "the key straps the held tool on", "minecraft:air/minecraft:iron_axe", both);
        s.server(server -> Scenarios.sp(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE))).waitTicks(5)
            .run(mc -> ClientPlayNetworking.send(new SwapToolPayload())).waitTicks(8);
        check(s, "with one in hand they trade places", "minecraft:iron_axe/minecraft:diamond_pickaxe", both);
        s.server(server -> Scenarios.sp(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 5))).waitTicks(5)
            .run(mc -> ClientPlayNetworking.send(new SwapToolPayload())).waitTicks(8);
        check(s, "dirt does not go on the strap", "minecraft:dirt/minecraft:diamond_pickaxe", both);
    }

    private static void pipes(Script s) {
        BlockPos[] at = new BlockPos[1];
        start(s, () -> null);
        s.server(server -> {
            at[0] = new BlockPos(2, Scenarios.ground, 2);
            server.overworld().setBlockAndUpdate(at[0], Bags.block(Tier.NETHERITE).defaultBlockState());
            ((BagBlockEntity) server.overworld().getBlockEntity(at[0])).put(bag(Tier.NETHERITE, Gadgets.POCKETS), server.overworld().getGameTime());
        }).waitTicks(5);
        check(s, "pipes put things in and take them out", "300/300/100/200", server -> {
            var storage = ItemStorage.SIDED.find(server.overworld(), at[0], Direction.UP);
            if (storage == null) return "no storage";
            ItemVariant stone = ItemVariant.of(Items.COBBLESTONE);
            long in, out;
            try (Transaction t = Transaction.openOuter()) {
                in = storage.insert(stone, 300, t);
                t.commit();
            }
            long there = stored(server, at[0]);
            try (Transaction t = Transaction.openOuter()) {
                out = storage.extract(stone, 100, t);
                t.commit();
            }
            return in + "/" + there + "/" + out + "/" + stored(server, at[0]);
        });
        check(s, "a pipe that changes its mind changes nothing", "200", server -> {
            var storage = ItemStorage.SIDED.find(server.overworld(), at[0], Direction.UP);
            try (Transaction t = Transaction.openOuter()) {
                storage.extract(ItemVariant.of(Items.COBBLESTONE), 150, t);
                storage.insert(ItemVariant.of(Items.DIRT), 500, t);
            }
            return stored(server, at[0]);
        });
    }

    private static long stored(MinecraftServer server, BlockPos pos) {
        ItemStack bag = ((BagBlockEntity) server.overworld().getBlockEntity(pos)).bag();
        long n = bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().mapToInt(ItemStack::getCount).sum();
        List<Integer> extra = bag.get(Bags.EXTRA);
        if (extra != null) for (int more : extra) n += more;
        return n;
    }

    private static void settings(Script s) {
        start(s, () -> {
            ItemStack bag = bag(Tier.LEATHER);
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
            return bag;
        });
        s.run(mc -> Config.use(new Config.Shared(2, 3, 6, 4, List.of("void"), List.of("minecraft:bedrock", "#minecraft:logs"))))
            .server(server -> {
                Scenarios.sp(server).getInventory().setItem(0, new ItemStack(Items.BEDROCK, 3));
                Scenarios.sp(server).getInventory().setItem(1, new ItemStack(Items.OAK_LOG, 3));
                Scenarios.sp(server).getInventory().setItem(2, new ItemStack(Gadgets.VOID));
            });
        Scenarios.openKey(s);
        for (int i = 0; i < 2; i++) {
            int at = i;
            s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, own((BagMenu) mc.player.containerMenu, at), 0, ContainerInput.QUICK_MOVE, mc.player)).waitTicks(3);
        }
        check(s, "two rows in a leather bag, banned things stay out, a gadget that is off fits nowhere", "2/3/3/false", server -> {
            ServerPlayer p = Scenarios.sp(server);
            int inBag = 0;
            for (int i = 0; i < 18; i++) if (menu(p).getSlot(i).getItem().is(Items.BEDROCK) || menu(p).getSlot(i).getItem().is(Items.OAK_LOG)) inBag++;
            return menu(p).getRowCount() + "/" + (carried(p, Items.BEDROCK) - inBag) + "/" + carried(p, Items.OAK_LOG) + "/" + menu(p).getSlot(menu(p).gadgetIndex()).mayPlace(new ItemStack(Gadgets.VOID));
        });
        s.run(mc -> mc.player.closeContainer()).waitTicks(4).run(mc -> Config.load());
    }

    /** With the Trinkets mod in: the bag sits in its back slot and works from there. Run with --addon trinkets. */
    static void trinkets(Script s) {
        s.run(mc -> {
            mc.options.guiScale().set(3);
            mc.resizeGui();
        });
        start(s, () -> null);
        check(s, "Trinkets has a back slot", "true", server -> Bags.slotElsewhere(Scenarios.sp(server)));
        s.server(server -> {
            ItemStack bag = bag(Tier.IRON, Gadgets.REFILL);
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5))));
            Scenarios.sp(server).setItemInHand(InteractionHand.MAIN_HAND, bag);
        }).waitTicks(5).run(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND)).waitTicks(10);
        check(s, "using the bag puts it in the Trinkets slot", "true/false/true", server -> {
            ServerPlayer p = Scenarios.sp(server);
            return Bags.isBag(Bags.worn(p)) + "/" + p.hasAttached(Bags.BACK) + "/" + p.getMainHandItem().isEmpty();
        });
        s.check("pack: the client sees it on the back too", mc -> Bags.isBag(Bags.worn(mc.player)) ? null : "not worn");
        Scenarios.openKey(s);
        s.check("pack: the key opens it", mc -> mc.player.containerMenu instanceof BagMenu menu && menu.getSlot(0).getItem().is(Items.DIAMOND) ? null : "not open");
        click(s, 0, 0, ContainerInput.QUICK_MOVE);
        s.run(mc -> mc.player.closeContainer()).waitTicks(5);
        check(s, "taking things out is kept", "5/0", server -> carried(Scenarios.sp(server), Items.DIAMOND) + "/"
            + Bags.worn(Scenarios.sp(server)).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().count());
        s.run(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))).waitTicks(10).capture("trinkets-inventory", 1).waitTicks(4)
            .run(mc -> mc.gui.setScreen(null)).waitTicks(4)
            .run(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK)).waitTicks(10).capture("trinkets-worn", 1).waitTicks(4)
            .run(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        Scenarios.kill(s);
        check(s, "death drops it once", "1", server -> {
            ServerPlayer p = Scenarios.sp(server);
            int n = Bags.isBag(Bags.worn(p)) ? 1 : 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Bags.isBag(p.getInventory().getItem(i))) n++;
            return n + server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64), e -> Bags.isBag(e.getItem())).size();
        });
    }

    private static void pictures(Script s) {
        for (Tier tier : List.of(Tier.LEATHER, Tier.IRON, Tier.NETHERITE)) {
            start(s, () -> {
                ItemStack bag = switch (tier) {
                    case LEATHER -> bag(tier, Gadgets.VOID);
                    case IRON -> bag(tier, Gadgets.MAGNET, Gadgets.CRAFTING, Gadgets.POCKETS);
                    case NETHERITE -> bag(tier, Gadgets.MAGNET, Gadgets.REFILL, Gadgets.BEDROLL, Gadgets.POCKETS, Gadgets.VOID, Gadgets.CRAFTING, Gadgets.SNACK);
                };
                List<ItemStack> gadgets = new ArrayList<>(bag.get(Bags.GADGETS).itemCopies().toList());
                for (ItemStack g : gadgets) {
                    if (g.is(Gadgets.MAGNET)) g.set(Bags.FILTER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND), new ItemStack(Items.RAW_IRON), new ItemStack(Items.RAW_GOLD), new ItemStack(Items.COAL))));
                    if (g.is(Gadgets.VOID)) g.set(Bags.FILTER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLED_DEEPSLATE), new ItemStack(Items.DIRT))));
                }
                bag.set(Bags.GADGETS, ItemContainerContents.fromItems(gadgets));
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.RAW_IRON, 64), new ItemStack(Items.BREAD, 12), new ItemStack(Items.TORCH, 40))));
                if (tier != Tier.LEATHER) bag.set(Bags.EXTRA, List.of(192, 74));
                bag.set(Bags.LANTERN, ItemContainerContents.fromItems(List.of(new ItemStack(Items.LANTERN))));
                bag.set(Bags.TOOL, ItemContainerContents.fromItems(List.of(new ItemStack(Items.IRON_PICKAXE))));
                return bag;
            });
            Scenarios.openKey(s);
            s.waitTicks(8).capture("pack-" + tier.id, 1).waitTicks(4);
        }
        s.run(mc -> mc.player.closeContainer()).waitTicks(4);
        check(s, "every gadget has its recipe", "[]", server -> {
            List<String> missing = new ArrayList<>(Gadgets.IDS);
            missing.removeIf(id -> server.getRecipeManager().getRecipes().stream().anyMatch(r -> r.id().identifier().getPath().equals(id) && r.id().identifier().getNamespace().equals("profets_backpack")));
            return missing;
        });
    }
}
