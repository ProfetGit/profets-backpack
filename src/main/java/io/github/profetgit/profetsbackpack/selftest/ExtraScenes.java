package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import io.github.profetgit.profetsbackpack.bag.BackSlot;
import io.github.profetgit.profetsbackpack.bag.BagKeyPayload;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import io.github.profetgit.profetsbackpack.bag.Bedroll;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** Scenes for the back slot, the screens, the bedroll, cauldron washing and the owner lock. */
final class ExtraScenes {
    private ExtraScenes() {}

    private static String result = "";

    private static ItemStack stocked() {
        ItemStack bag = new ItemStack(Bags.item(Tier.IRON));
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5))));
        Bags.GADGETS.set(bag, List.of(new ItemStack(Gadgets.MAGNET)));
        return bag;
    }

    private static void clean(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        ServerLevel level = server.overworld();
        p.closeContainer();
        Bags.put(p, ItemStack.EMPTY);
        p.getInventory().clearContent();
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(ItemEntity::discard);
        Scenarios.command(server, "time set noon");
        Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 20");
    }

    /** Bags, diamonds and magnets everywhere the player owns: inventory, back, cursor. */
    private static String tally(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) all.add(p.getInventory().getItem(i));
        all.add(Bags.worn(p));
        all.add(p.containerMenu.getCarried());
        int bags = 0, diamonds = 0, magnets = 0;
        for (ItemStack stack : all) {
            if (!Bags.isBag(stack)) continue;
            bags++;
            diamonds += stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                .filter(i -> i.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
            if (Gadgets.has(stack, Gadgets.MAGNET)) magnets++;
        }
        return "bags=" + bags + " diamonds=" + diamonds + " magnets=" + magnets;
    }

    private static final String BAG = "bags=1 diamonds=5 magnets=1";

    static Object field(Object owner, Class<?> type, String name) {
        try {
            var f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Puts the pointer on a slot, the way the screen itself finds the hovered slot. */
    static double[] point(Minecraft mc, double x, double y) {
        try {
            for (String[] axis : new String[][] {{"xpos", "x"}, {"ypos", "y"}}) {
                var f = MouseHandler.class.getDeclaredField(axis[0]);
                f.setAccessible(true);
                var w = mc.getWindow();
                f.setDouble(mc.mouseHandler, axis[1].equals("x") ? x * w.getScreenWidth() / w.getGuiScaledWidth() : y * w.getScreenHeight() / w.getGuiScaledHeight());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return new double[] {x, y};
    }

    private static Slot slot(Minecraft mc, Predicate<Slot> which) {
        for (Slot slot : ((AbstractContainerScreen<?>) mc.gui.screen()).getMenu().slots) if (which.test(slot)) return slot;
        throw new IllegalStateException("no such slot on " + mc.gui.screen());
    }

    private static final Predicate<Slot> BACK = slot -> slot instanceof BackSlot || slot.x == BackSlot.CREATIVE_X && slot.y == BackSlot.CREATIVE_Y;

    private static Predicate<Slot> inv(int index) {
        return slot -> slot.container instanceof Inventory && slot.getContainerSlot() == index;
    }

    /** A real press and release on a slot. */
    private static void click(Minecraft mc, Predicate<Slot> which, int button, int modifiers) {
        double[] at = hover(mc, which);
        var event = new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(button, modifiers));
        mc.gui.screen().mouseClicked(event, false);
        if (mc.gui.screen() != null) mc.gui.screen().mouseReleased(event);
    }

    private static double[] hover(Minecraft mc, Predicate<Slot> which) {
        Slot slot = slot(mc, which);
        int left = (int) field(mc.gui.screen(), AbstractContainerScreen.class, "leftPos"), top = (int) field(mc.gui.screen(), AbstractContainerScreen.class, "topPos");
        return point(mc, left + slot.x + 8, top + slot.y + 8);
    }

    private static void swap(Minecraft mc, Predicate<Slot> which, int hotbar) {
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot(mc, which).index, hotbar, ContainerInput.SWAP, mc.player);
    }

    private static void inventory(Script s) {
        s.run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))).waitTicks(10);
    }

    /** Worn or not, everything counted on the server, and whether the client sees the same back slot. */
    private static void expect(Script s, String name, String want) {
        s.waitTicks(10).server(server -> result = (Bags.worn(Scenarios.sp(server)).isEmpty() ? "off " : "worn ") + tally(server))
            .check("button: " + name, mc -> {
                boolean client = Bags.worn(mc.player).isEmpty() == result.startsWith("off");
                return result.equals(want) && client ? null : result + (client ? "" : ", client differs");
            });
    }

    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT, RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;
    private static final String TWO = "bags=2 diamonds=5 magnets=1";

    /** The back slot: every way a bag can go in and out of it, in survival and creative. */
    static void button(Script s) {
        s.server(server -> {
            clean(server);
            Bags.put(Scenarios.sp(server), stocked());
            Scenarios.sp(server).getInventory().setItem(8, new ItemStack(Items.APPLE, 3));
        }).waitTicks(10);
        inventory(s);
        s.run(mc -> click(mc, BACK, RIGHT, 0))
            .until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu).waitTicks(5)
            .check("button: right-click opens the worn bag", mc -> mc.player.containerMenu instanceof BagMenu menu
                && menu.getSlot(0).getItem().is(Items.DIAMOND) ? null : "no bag menu with the diamonds")
            .run(mc -> mc.player.closeContainer());
        expect(s, "opening moves nothing", "worn " + BAG);
        inventory(s);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }).waitTicks(5).run(mc -> click(mc, BACK, LEFT, 1));
        expect(s, "shift-click with a full inventory keeps the bag on", "worn " + BAG);
        s.run(mc -> click(mc, inv(8), LEFT, 0)).waitTicks(5).run(mc -> click(mc, BACK, LEFT, 0)).waitTicks(5)
            .check("button: the slot refuses anything but a bag", mc -> mc.player.containerMenu.getCarried().is(Items.APPLE) ? null : "carried " + mc.player.containerMenu.getCarried())
            .run(mc -> click(mc, inv(8), LEFT, 0));
        expect(s, "nothing moved by it", "worn " + BAG);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.DIRT)) p.getInventory().setItem(i, ItemStack.EMPTY);
        }).waitTicks(5).run(mc -> click(mc, BACK, LEFT, 1));
        expect(s, "shift-click takes it off", "off " + BAG);
        s.run(mc -> click(mc, slot -> slot.container instanceof Inventory && Bags.isBag(slot.getItem()), LEFT, 1));
        expect(s, "shift-click puts it on", "worn " + BAG);
        s.run(mc -> click(mc, BACK, LEFT, 0));
        expect(s, "picked up onto the cursor", "off " + BAG);
        s.run(mc -> click(mc, BACK, LEFT, 0));
        expect(s, "put back from the cursor", "worn " + BAG);
        s.run(mc -> swap(mc, BACK, 3));
        expect(s, "number key moves it to the hotbar", "off " + BAG);
        s.run(mc -> swap(mc, BACK, 3));
        expect(s, "number key moves it back", "worn " + BAG);
        s.server(server -> Scenarios.sp(server).getInventory().setItem(4, new ItemStack(Bags.item(Tier.LEATHER)))).waitTicks(5)
            .run(mc -> click(mc, inv(4), LEFT, 1));
        expect(s, "a second bag does not replace the worn one", "worn " + TWO);
        s.run(mc -> click(mc, slot -> slot.container instanceof Inventory && Bags.isBag(slot.getItem()), LEFT, 0)).waitTicks(5).run(mc -> click(mc, BACK, LEFT, 0)).waitTicks(5)
            .check("button: a bag on the cursor trades places with the worn one", mc -> mc.player.containerMenu.getCarried().is(Bags.item(Tier.IRON))
                && Bags.worn(mc.player).is(Bags.item(Tier.LEATHER)) ? null : "carried " + mc.player.containerMenu.getCarried());
        expect(s, "both bags still there", "worn " + TWO);
        s.run(mc -> click(mc, BACK, LEFT, 0)).waitTicks(5).run(mc -> click(mc, inv(4), LEFT, 0)).waitTicks(5)
            .server(server -> Scenarios.sp(server).getInventory().setItem(4, ItemStack.EMPTY)).waitTicks(5)
            .run(mc -> mc.gameMode.handleContainerInput(0, slot(mc, BACK).index, 0, ContainerInput.THROW, mc.player)).waitTicks(5)
            .server(server -> result = Bags.worn(Scenarios.sp(server)).isEmpty() + " " + Scenarios.sp(server).level()
                .getEntitiesOfClass(ItemEntity.class, Scenarios.sp(server).getBoundingBox().inflate(16), e -> Bags.isBag(e.getItem())).size())
            .check("button: the drop key drops the worn bag once", mc -> result.equals("true 1") ? null : result)
            .run(mc -> mc.gui.setScreen(null)).waitTicks(5);
        creative(s);
    }

    private static void creative(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.command(server, "gamemode creative @p");
            Bags.put(Scenarios.sp(server), stocked());
        }).waitTicks(10)
            .run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))).until("the creative screen", 40, mc -> mc.gui.screen() instanceof CreativeModeInventoryScreen)
            .run(mc -> {
                try {
                    var show = CreativeModeInventoryScreen.class.getDeclaredMethod("showTab", CreativeModeTab.class);
                    show.setAccessible(true);
                    show.invoke(mc.gui.screen(), BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.INVENTORY));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }).waitTicks(5).run(mc -> hover(mc, slot -> slot.container instanceof Inventory)).waitTicks(3).capture("ui-creative", 1).waitTicks(4)
            .run(mc -> click(mc, BACK, LEFT, 0));
        s.waitTicks(10).server(server -> result = String.valueOf(Bags.worn(Scenarios.sp(server)).isEmpty()))
            .check("button: creative: taken off onto the cursor", mc -> result.equals("true") && Bags.isBag(mc.player.inventoryMenu.getCarried()) ? null : result)
            .run(mc -> click(mc, BACK, LEFT, 0));
        expect(s, "creative: put back on with its contents", "worn " + BAG);
        s.run(mc -> click(mc, BACK, RIGHT, 0)).until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu).waitTicks(5)
            .check("button: creative: right-click opens it", mc -> mc.player.containerMenu.getSlot(0).getItem().is(Items.DIAMOND) ? null : "no diamonds")
            .run(mc -> mc.player.closeContainer());
        expect(s, "creative: opening moves nothing", "worn " + BAG);
        s.server(server -> {
            Scenarios.command(server, "gamemode survival @p");
            clean(server);
        }).waitTicks(5);
    }

    /** Pictures of every screen, empty and filled. */
    static void ui(Script s) {
        s.run(mc -> {
            mc.options.guiScale().set(3);
            mc.resizeGui();
        }).server(ExtraScenes::clean).waitTicks(10);
        inventory(s);
        shot(s, "ui-inventory-empty", inv(4));
        s.server(server -> Bags.put(Scenarios.sp(server), stocked())).waitTicks(10);
        shot(s, "ui-inventory-worn", inv(4));
        s.run(ExtraScenes::recipeBook).waitTicks(5);
        shot(s, "ui-inventory-book", inv(4));
        s.run(ExtraScenes::recipeBook).waitTicks(5);
        shot(s, "ui-inventory-hover", BACK);
        s.run(mc -> mc.gui.setScreen(null)).waitTicks(5);
        for (Tier tier : Tier.values()) {
            String name = "ui-" + tier.name().toLowerCase(java.util.Locale.ROOT);
            bag(s, tier, false);
            shot(s, name + "-empty", slot -> slot.index == 0);
            if (tier == Tier.NETHERITE) {
                shot(s, "ui-tip-lantern", slot -> slot.index == ((BagMenu) Minecraft.getInstance().player.containerMenu).lanternIndex());
                shot(s, "ui-tip-gadget", slot -> slot.index == ((BagMenu) Minecraft.getInstance().player.containerMenu).gadgetIndex());
                shot(s, "ui-tip-bedroll", slot -> slot.index == ((BagMenu) Minecraft.getInstance().player.containerMenu).gadgetIndex() + 2);
            } else {
                shot(s, "ui-tip-" + tier.id, slot -> slot.index == ((BagMenu) Minecraft.getInstance().player.containerMenu).gadgetIndex());
            }
            bag(s, tier, true);
            shot(s, name + "-full", slot -> slot.index == 0);
            pressSwitch(s, tier, false);
            pressSwitch(s, tier, true);
            s.check("ui: " + tier.id + ": every gadget slot is filled, none lost", mc -> {
                BagMenu menu = (BagMenu) mc.player.containerMenu;
                int filled = 0;
                for (int i = 0; i < menu.gadgetSlots(); i++) if (menu.getSlot(menu.gadgetIndex() + i).hasItem()) filled++;
                return filled == tier.gadgetSlots && menu.gadgetSlots() == tier.gadgetSlots ? null : filled + " of " + menu.gadgetSlots();
            }).server(server -> result = String.valueOf(tier != Tier.NETHERITE || Gadgets.has(Bags.worn(Scenarios.sp(server)), Gadgets.BEDROLL)))
                .check("ui: " + tier.id + ": gadgets kept on the bag", mc -> result.equals("true") ? null : "bedroll lost");
        }
        shot(s, "ui-lantern-tip", slot -> slot.index == ((BagMenu) Minecraft.getInstance().player.containerMenu).lanternIndex());
        pressSwitch(s, Tier.NETHERITE, false);
        shot(s, "ui-magnet-off", slot -> slot.index == 0);
        s.run(mc -> mc.player.closeContainer()).waitTicks(5)
            .server(ExtraScenes::clean).waitTicks(5);
    }

    private static void recipeBook(Minecraft mc) {
        for (var widget : mc.gui.screen().children()) {
            if (widget instanceof net.minecraft.client.gui.components.ImageButton button) {
                var event = new MouseButtonEvent(button.getX() + 5, button.getY() + 5, new MouseButtonInfo(LEFT, 0));
                mc.gui.screen().mouseClicked(event, false);
                mc.gui.screen().mouseReleased(event);
                return;
            }
        }
        throw new IllegalStateException("no recipe book button");
    }

    private static void pressSwitch(Script s, Tier tier, boolean on) {
        s.run(mc -> {
            int left = (int) field(mc.gui.screen(), AbstractContainerScreen.class, "leftPos"), top = (int) field(mc.gui.screen(), AbstractContainerScreen.class, "topPos");
            double[] at = point(mc, left + BagMenu.GADGET_X + 8, top + BagMenu.GADGET_Y + tier.gadgetSlots * BagMenu.GADGET_STEP + 10);
            var event = new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(LEFT, 0));
            mc.gui.screen().mouseClicked(event, false);
            mc.gui.screen().mouseReleased(event);
        }).waitTicks(10).check("ui: " + tier.id + ": a click switches the magnet " + (on ? "on" : "off"),
            mc -> ((BagMenu) mc.player.containerMenu).magnetOn() == on ? null : "it did not");
    }

    private static void bag(Script s, Tier tier, boolean full) {
        s.run(mc -> mc.player.closeContainer()).waitTicks(5).server(server -> {
            ItemStack bag = new ItemStack(Bags.item(tier));
            if (full) {
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.BREAD, 12), new ItemStack(Items.TORCH, 40))));
                Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
                Bags.GADGETS.set(bag, switch (tier) {
                    case LEATHER -> List.of(new ItemStack(Gadgets.MAGNET));
                    case IRON -> List.of(new ItemStack(Gadgets.MAGNET), new ItemStack(Gadgets.REFILL), new ItemStack(Gadgets.POCKETS));
                    case NETHERITE -> List.of(new ItemStack(Gadgets.MAGNET), new ItemStack(Gadgets.REFILL), new ItemStack(Gadgets.POCKETS), new ItemStack(Gadgets.BEDROLL), new ItemStack(Gadgets.VOID), new ItemStack(Gadgets.CRAFTING), new ItemStack(Gadgets.SNACK));
                });
            }
            Bags.put(Scenarios.sp(server), bag);
        }).waitTicks(8).run(mc -> io.github.profetgit.profetsbackpack.platform.Platform.get().toServer(new BagKeyPayload(false)))
            .until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu).waitTicks(8);
    }

    private static void shot(Script s, String name, Predicate<Slot> pointer) {
        s.run(mc -> hover(mc, pointer)).waitTicks(4).capture(name, 1).waitTicks(4);
    }

    // ------------------------------------------------------------ recipes (pictures for the page)

    private static void table(Script s, String name, net.minecraft.world.level.block.Block block, java.util.function.Consumer<net.minecraft.world.inventory.AbstractContainerMenu> fill, Tier made, int result) {
        s.server(server -> {
            ExtraScenes.clean(server);
            ServerPlayer p = Scenarios.sp(server);
            p.setShiftKeyDown(false);
            BlockPos at = new BlockPos(0, Scenarios.ground, Z);
            server.overworld().setBlockAndUpdate(at, block.defaultBlockState());
        }).waitTicks(5).run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(0.5, Scenarios.ground + 1.0, Z + 0.5), Direction.UP, new BlockPos(0, Scenarios.ground, Z), false)))
            .waitTicks(15)
            .server(server -> fill.accept(Scenarios.sp(server).containerMenu))
            .waitTicks(15)
            .check(name + " makes the " + made.id + " backpack", mc -> mc.player.containerMenu.getSlot(result).getItem().is(Bags.item(made)) ? null : "result is " + mc.player.containerMenu.getSlot(result).getItem())
            .capture(name, 1).waitTicks(6)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
    }

    static void recipes(Script s) {
        s.run(mc -> {
            mc.options.guiScale().set(3);
            mc.resizeGui();
        }).waitTicks(5);
        net.minecraft.world.item.Item[] leather = {net.minecraft.world.item.Items.LEATHER, net.minecraft.world.item.Items.STRING, net.minecraft.world.item.Items.LEATHER,
            net.minecraft.world.item.Items.LEATHER, net.minecraft.world.item.Items.CHEST, net.minecraft.world.item.Items.LEATHER,
            net.minecraft.world.item.Items.LEATHER, net.minecraft.world.item.Items.LEATHER, net.minecraft.world.item.Items.LEATHER};
        table(s, "recipe-leather", net.minecraft.world.level.block.Blocks.CRAFTING_TABLE, menu -> {
            for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(new net.minecraft.world.item.ItemStack(leather[i]));
        }, Tier.LEATHER, 0);
        table(s, "recipe-iron", net.minecraft.world.level.block.Blocks.CRAFTING_TABLE, menu -> {
            for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(i == 4 ? new net.minecraft.world.item.ItemStack(Bags.item(Tier.LEATHER)) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
        }, Tier.IRON, 0);
        table(s, "recipe-netherite", net.minecraft.world.level.block.Blocks.SMITHING_TABLE, menu -> {
            menu.getSlot(0).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
            menu.getSlot(1).set(new net.minecraft.world.item.ItemStack(Bags.item(Tier.IRON)));
            menu.getSlot(2).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_INGOT));
        }, Tier.NETHERITE, 3);
    }

    // ------------------------------------------------------------ bedroll

    private static final int Z = 2;

    private static void roll(Script s, double fy) {
        s.run(mc -> {
            BlockPos pos = new BlockPos(0, Scenarios.ground, Z);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0.5, Scenarios.ground + fy, Z + 0.5), Direction.UP, pos, false));
        }).waitTicks(20);
    }

    private static String sleeping(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        return p.isSleeping() + "";
    }

    private static void bagWithBedroll(MinecraftServer server) {
        clean(server);
        Scenarios.command(server, "weather clear");
        Scenarios.command(server, "fill -10 " + (Scenarios.ground - 1) + " -10 10 " + (Scenarios.ground - 1) + " 10 minecraft:stone");
        Scenarios.command(server, "fill -10 " + Scenarios.ground + " -10 10 " + (Scenarios.ground + 6) + " 10 minecraft:air");
        ServerPlayer p = Scenarios.sp(server);
        ItemStack bag = new ItemStack(Bags.item(Tier.IRON));
        Bags.GADGETS.set(bag, List.of(new ItemStack(Gadgets.BEDROLL)));
        Bags.put(p, bag);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    static void bedroll(Script s) {
        s.server(server -> {
            bagWithBedroll(server);
            Scenarios.command(server, "time set noon");
        }).waitTicks(10)
            .run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8)
            .run(mc -> net.minecraft.client.KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B))).waitTicks(10)
            .run(mc -> mc.options.keyShift.setDown(false)).waitTicks(10)
            .server(server -> {
                var level = server.overworld();
                result = (level.getBlockEntity(new BlockPos(0, Scenarios.ground, 1)) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity e
                    && Gadgets.has(e.bag(), Gadgets.BEDROLL)) + "";
            })
            .check("bedroll: bag with a bedroll is set down", mc -> result.equals("true") ? null : "no bag block with bedroll in front: " + result)
            .server(server -> Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " -1.5 0 10")).waitTicks(5)
            .server(server -> {
                Scenarios.command(server, "setblock 0 " + Scenarios.ground + " 1 minecraft:air");
                Scenarios.command(server, "setblock 0 " + Scenarios.ground + " " + Z
                    + " profets_backpack:iron_backpack[facing=north]{bag:{id:\"profets_backpack:iron_backpack\",count:1}}");
                var level = server.overworld();
                if (level.getBlockEntity(new BlockPos(0, Scenarios.ground, Z)) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity e) {
                    ItemStack bag = e.bag();
                    Bags.GADGETS.set(bag, List.of(new ItemStack(Gadgets.BEDROLL)));
                }
                Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 15");
            }).waitTicks(10);
        roll(s, 0.62 * Tier.SIZE);
        s.server(server -> result = sleeping(server))
            .check("bedroll: refused in daylight", mc -> result.equals("false") ? null : "slept at noon")
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        s.server(server -> {
            Scenarios.command(server, "gamerule advance_time true"); // the scene glow stops the clock, and then no night is skipped
            Scenarios.command(server, "time set 14000");
        }).waitTicks(5);
        roll(s, 0.2);
        s.until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu)
            .check("bedroll: a click on the bag body opens it, not the bed", mc -> !mc.player.isSleeping() ? null : "slept")
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(7, Scenarios.ground, 7), 0, 0), false), false);
            respawn = p.getRespawnConfig();
        }).run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(10);
        roll(s, 0.62 * Tier.SIZE);
        s.capture("bedroll-sleep", 90)
            .server(server -> result = sleeping(server))
            .check("bedroll: right-click on the roll at night makes the player sleep", mc -> result.equals("true") ? null : "not sleeping")
            .check("bedroll: the client sees the sleeper", mc -> mc.player.isSleeping() ? null : "client not sleeping")
            .server(server -> result = lying(Scenarios.sp(server).position()))
            .check("bedroll: the sleeper lies on the ground beside the bag", mc -> result.isEmpty() ? null : result)
            .check("bedroll: and also as the client sees it", mc -> lying(mc.player.position()).isEmpty() ? null : lying(mc.player.position()))
            .server(server -> result = (Scenarios.sp(server).getRespawnConfig() == null ? "null" : Scenarios.sp(server).getRespawnConfig().toString()))
            .check("bedroll: the respawn point is unchanged", mc -> result.equals(respawn.toString()) ? null : result + " vs " + respawn)
            .until("night skipped and the sleeper woken", 400, mc -> !mc.player.isSleeping())
            .server(server -> result = server.overworld().isDarkOutside() + " " + Scenarios.sp(server).isSleeping())
            .check("bedroll: the night is skipped and the player is up", mc -> result.equals("false false") ? null : result)
            .server(server -> result = server.overworld().getBlockEntity(new BlockPos(0, Scenarios.ground, Z)) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity e
                ? e.matOut() + " " + (Scenarios.sp(server).getY() < Scenarios.ground + 0.1) : "no bag")
            .check("bedroll: rolled up again, the player stands on the ground", mc -> result.equals("false true") ? null : result)
            .server(server -> result = Scenarios.sp(server).getRespawnConfig().toString())
            .check("bedroll: the respawn point is still unchanged after waking", mc -> result.equals(respawn.toString()) ? null : result)
            .until("capture", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON))
            .server(server -> {
                Scenarios.command(server, "time set 14000");
                Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 15");
            }).waitTicks(10);
        roll(s, 0.62 * Tier.SIZE);
        s.check("bedroll: asleep again", mc -> mc.player.isSleeping() ? null : "not sleeping")
            .server(server -> Scenarios.command(server, "setblock 0 " + Scenarios.ground + " " + Z + " minecraft:air destroy")).waitTicks(10)
            .check("bedroll: breaking the bag wakes the sleeper", mc -> !mc.player.isSleeping() ? null : "still asleep")
            .server(server -> {
                bagWithBedroll(server);
                var level = server.overworld();
                ServerPlayer p = Scenarios.sp(server);
                BlockState state = Bags.block(Tier.IRON).defaultBlockState();
                result = "";
                for (var key : List.of(Level.NETHER, Level.END)) {
                    ServerLevel other = server.getLevel(key);
                    if (other == null) {
                        result += key.identifier() + " missing; ";
                        continue;
                    }
                    BedRule rule = ((io.github.profetgit.profetsbackpack.bag.BagBlock) state.getBlock()).getBedRule(other, BlockPos.ZERO);
                    if (rule != Bedroll.REFUSED) result += key.identifier() + " rule " + rule + "; ";
                }
                if (Bedroll.rule(BedRule.DESTROY_ON_USE) != Bedroll.REFUSED) result += "destroy_on_use not refused; ";
                BedRule day = Bedroll.rule(BedRule.CAN_SLEEP_WHEN_DARK);
                if (day.canSetSpawn(level) || day.destroyOnLeave() || day.canSleep() != BedRule.Rule.WHEN_DARK) result += "overworld rule wrong: " + day;
            })
            .check("bedroll: nether and end refuse with a message, nothing set, nothing destroyed", mc -> result.isEmpty() ? null : result);
    }

    private static ServerPlayer.RespawnConfig respawn;

    private static String lying(Vec3 at) {
        double y = at.y - Scenarios.ground, z = at.z;
        return y > 0.1 && y < 0.4 && z < Z && z > Z - 0.6 && Math.abs(at.x - 0.5) < 0.05 ? "" : "lies at " + at;
    }

    // ------------------------------------------------------------ setting down with empty hands

    /** {@code up}: blocks above the floor the player stands on (the ground height is only known while the test runs). */
    private static void click(Script s, int x, int up, int z, Direction side) {
        s.run(mc -> {
            int y = Scenarios.ground + up;
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(x + 0.5, y + (side == Direction.UP ? 1 : 0.5), z + 0.5), side, new BlockPos(x, y, z), false));
        });
    }

    private static void where(Script s, String name, String wanted) {
        s.server(server -> result = (Bags.worn(Scenarios.sp(server)).isEmpty() ? "" : "worn ")
                + (server.overworld().getBlockEntity(new BlockPos(0, Scenarios.ground, Z)) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity ? "down" : ""))
            .check("setdown: " + name, mc -> result.trim().equals(wanted) ? null : "bag is '" + result + "'");
    }

    static void setdown(Script s) {
        s.server(server -> {
            bagWithBedroll(server);
            Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 40");
            Scenarios.command(server, "setblock 1 " + Scenarios.ground + " 2 minecraft:chest");
        }).waitTicks(10);
        click(s, 0, -1, Z, Direction.UP);
        s.waitTicks(10);
        where(s, "without sneaking nothing happens", "worn");
        s.run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8);
        click(s, 1, 0, Z, Direction.UP);
        s.until("the chest", 60, mc -> mc.player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        where(s, "a sneaking click on a chest opens the chest", "worn");
        s.run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8)
            .server(server -> Scenarios.sp(server).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING))).waitTicks(5);
        click(s, 0, -1, Z, Direction.UP);
        s.waitTicks(10);
        where(s, "with something in the other hand nothing happens", "worn");
        s.server(server -> Scenarios.sp(server).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY)).waitTicks(5);
        click(s, 0, -1, Z, Direction.UP);
        s.waitTicks(4);
        where(s, "sneak and click the ground with empty hands sets it down", "down");
        for (int i = 0; i < 5; i++) {
            click(s, 0, 0, Z, Direction.UP);
            s.waitTicks(4);
        }
        where(s, "holding the button does not pick it up again", "down");
        s.check("setdown: holding the button does not open it", mc -> !(mc.player.containerMenu instanceof BagMenu) ? null : "opened")
            .waitTicks(12);
        click(s, 0, 0, Z, Direction.UP);
        s.waitTicks(10);
        s.capture("setdown-again", 1).waitTicks(4);
        where(s, "a click in the same sneak leaves it standing", "down");
        s.check("setdown: a click in the same sneak opens it", mc -> mc.player.containerMenu instanceof BagMenu ? null : "no bag screen")
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .run(mc -> mc.options.keyShift.setDown(false)).waitTicks(8)
            .run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8);
        click(s, 0, 0, Z, Direction.UP);
        s.waitTicks(4);
        where(s, "a new sneak click picks it up", "worn");
        for (int i = 0; i < 4; i++) {
            click(s, 0, -1, Z, Direction.UP);
            s.waitTicks(4);
        }
        where(s, "and holding does not set it down again", "worn");
        s.waitTicks(12);
        click(s, 0, -1, Z, Direction.UP);
        s.waitTicks(4)
            .run(mc -> mc.options.keyShift.setDown(false)).waitTicks(5)
            .server(server -> Scenarios.command(server, "time set noon")).waitTicks(10);
        where(s, "set down again for the roll", "down");
        click(s, 0, 0, Z, Direction.UP);
        s.waitTicks(10).capture("setdown-roll", 1).waitTicks(4)
            .check("setdown: a click on the roll in daytime opens it", mc -> mc.player.containerMenu instanceof BagMenu ? null : "no bag screen")
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        offHand(s);
    }

    /** A real sneaking right-click on the set-down bag with something in one hand, held for longer than a tap. */
    private static void sneakHold(Script s, net.minecraft.world.item.Item main, net.minecraft.world.item.Item off, boolean film) {
        s.run(mc -> mc.options.keyShift.setDown(false)).waitTicks(10)
            .server(server -> {
                clean(server);
                Scenarios.command(server, "fill -3 " + Scenarios.ground + " -1 3 " + (Scenarios.ground + 2) + " 5 minecraft:air");
                Scenarios.command(server, "setblock 0 " + Scenarios.ground + " " + Z
                    + " profets_backpack:iron_backpack[facing=north]{bag:{id:\"profets_backpack:iron_backpack\",count:1}}");
                Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 27");
                ServerPlayer p = Scenarios.sp(server);
                p.getInventory().setSelectedSlot(0);
                if (main != Items.AIR) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(main, 5));
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(off, off == Items.SHIELD || off == Items.AIR ? 1 : 5));
            }).run(mc -> mc.player.getInventory().setSelectedSlot(0))
            .run(mc -> mc.options.keyShift.setDown(true)).waitTicks(20)
            .check("setdown: looking at the bag", mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(new BlockPos(0, Scenarios.ground, Z))
                ? null : "looking at " + mc.hitResult.getLocation());
        if (film) s.capture("shield-click", 180).waitTicks(12);
        s.run(mc -> {
            mc.options.keyUse.setDown(true);
            net.minecraft.client.KeyMapping.click(mc.options.keyUse.getDefaultKey());
        }).waitTicks(14);
    }

    private static void letGo(Script s) {
        s.run(mc -> mc.options.keyUse.setDown(false)).waitTicks(5)
            .run(mc -> mc.options.keyShift.setDown(false)).waitTicks(5);
    }

    /** Bags on the back, in the inventory, on the ground and lying around. */
    private static int bags(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        int n = Bags.worn(p).isEmpty() ? 0 : 1;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Bags.isBag(p.getInventory().getItem(i))) n++;
        n += server.overworld().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64), e -> Bags.isBag(e.getItem())).size();
        if (server.overworld().getBlockEntity(new BlockPos(0, Scenarios.ground, Z)) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity) n++;
        return n;
    }

    private static int placed(MinecraftServer server, net.minecraft.world.level.block.Block... blocks) {
        return (int) BlockPos.betweenClosedStream(-3, Scenarios.ground, -1, 3, Scenarios.ground + 2, 5)
            .filter(pos -> List.of(blocks).contains(server.overworld().getBlockState(pos).getBlock())).count();
    }

    private static void offHand(Script s) {
        sneakHold(s, Items.AIR, Items.SHIELD, true);
        where(s, "shield in the other hand, a sneak click picks the bag up", "worn");
        s.check("setdown: and the shield is not raised", mc -> !mc.player.isUsingItem() ? null : "using " + mc.player.getUseItem())
            .server(server -> result = bags(server) + " " + Scenarios.sp(server).isUsingItem())
            .check("setdown: one bag, and the server sees no shield up", mc -> result.equals("1 false") ? null : result);
        letGo(s);
        s.until("capture", 600, mc -> !SelfTest.capturing());

        sneakHold(s, Items.AIR, Items.TORCH, false);
        where(s, "torches in the other hand, a sneak click picks the bag up", "worn");
        s.server(server -> result = placed(server, net.minecraft.world.level.block.Blocks.TORCH, net.minecraft.world.level.block.Blocks.WALL_TORCH)
                + " " + Scenarios.sp(server).getOffhandItem().getCount() + " " + bags(server))
            .check("setdown: and no torch is placed, not even by holding the button", mc -> result.equals("0 5 1") ? null : "torches placed, held, bags: " + result)
            .check("setdown: nor on the client", mc -> mc.player.getOffhandItem().getCount() == 5 ? null : "holds " + mc.player.getOffhandItem());
        letGo(s);
        s.run(mc -> mc.options.keyUse.setDown(true))
            .run(mc -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getDefaultKey())).waitTicks(3)
            .run(mc -> mc.options.keyUse.setDown(false)).waitTicks(5)
            .server(server -> result = "" + placed(server, net.minecraft.world.level.block.Blocks.TORCH, net.minecraft.world.level.block.Blocks.WALL_TORCH))
            .check("setdown: the next click places a torch again", mc -> result.equals("1") ? null : "torches: " + result);

        // a block in the main hand is placed against the bag, as anywhere in the game
        sneakHold(s, Items.STONE, Items.AIR, false);
        where(s, "a block in the main hand leaves the bag standing", "down");
        s.server(server -> result = (placed(server, net.minecraft.world.level.block.Blocks.STONE) > 0) + " " + (Scenarios.sp(server).getMainHandItem().getCount() < 5))
            .check("setdown: and is placed", mc -> result.equals("true true") ? null : result);
        letGo(s);
    }

    // ------------------------------------------------------------ washing

    static void wash(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.command(server, "fill -10 " + (Scenarios.ground - 1) + " -10 10 " + (Scenarios.ground - 1) + " 10 minecraft:stone");
            Scenarios.command(server, "fill -10 " + Scenarios.ground + " -10 10 " + (Scenarios.ground + 6) + " 10 minecraft:air");
            Scenarios.command(server, "setblock 0 " + Scenarios.ground + " " + Z + " minecraft:water_cauldron[level=3]");
            ItemStack bag = stocked();
            Bags.COLOR.set(bag, net.minecraft.world.item.DyeColor.RED);
            ServerPlayer p = Scenarios.sp(server);
            p.getInventory().setSelectedSlot(0);
            p.getInventory().setItem(0, bag);
        }).run(mc -> mc.player.getInventory().setSelectedSlot(0)).waitTicks(10)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0.5, Scenarios.ground + 0.9, Z + 0.5), Direction.UP, new BlockPos(0, Scenarios.ground, Z), false)))
            .waitTicks(10)
            .server(server -> {
                ItemStack bag = Scenarios.sp(server).getInventory().getItem(0);
                var state = server.overworld().getBlockState(new BlockPos(0, Scenarios.ground, Z));
                result = Bags.COLOR.has(bag) + " " + tally(server) + " " + state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL);
            })
            .check("wash: colour gone, contents and gadgets kept, one layer used", mc -> result.equals("false " + BAG + " 2") ? null : result)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0.5, Scenarios.ground + 0.9, Z + 0.5), Direction.UP, new BlockPos(0, Scenarios.ground, Z), false)))
            .waitTicks(10)
            .server(server -> result = server.overworld().getBlockState(new BlockPos(0, Scenarios.ground, Z))
                .getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL) + "")
            .check("wash: an undyed bag costs no water", mc -> result.equals("2") ? null : "level " + result);
    }

    // ------------------------------------------------------------ owner lock

    private static void setOwnerOnly(boolean on) {
        try {
            java.nio.file.Files.writeString(io.github.profetgit.profetsbackpack.platform.Platform.get().configDir().resolve("profets_backpack_server.json"),
                "{\"magnetRange\":5,\"magnetEnabled\":true,\"ownerOnly\":" + on + "}");
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        io.github.profetgit.profetsbackpack.Config.load();
    }

    private static void clickBag(Script s, double fy) {
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(0.5, Scenarios.ground + fy, Z + 0.5), Direction.UP, new BlockPos(0, Scenarios.ground, Z), false))).waitTicks(10);
    }

    private static void setOwner(MinecraftServer server, java.util.UUID owner) {
        if (server.overworld().getBlockEntity(new BlockPos(0, Scenarios.ground, Z)) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity e) e.setOwner(owner);
    }

    static void owner(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.command(server, "fill -10 " + (Scenarios.ground - 1) + " -10 10 " + (Scenarios.ground - 1) + " 10 minecraft:stone");
            Scenarios.command(server, "fill -10 " + Scenarios.ground + " -10 10 " + (Scenarios.ground + 6) + " 10 minecraft:air");
            setOwnerOnly(true);
            server.getWorldData().overworldData().setAllowCommands(false);
            Bags.put(Scenarios.sp(server), stocked());
            Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 1.5 0 10");
        }).waitTicks(10)
            .run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8)
            .run(mc -> net.minecraft.client.KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B))).waitTicks(10)
            .run(mc -> mc.options.keyShift.setDown(false)).waitTicks(10)
            .server(server -> {
                var level = server.overworld();
                BlockPos pos = new BlockPos(0, Scenarios.ground, 2);
                result = (level.getBlockEntity(pos) instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity e
                    && e.mayUse(Scenarios.sp(server))) + "";
                setOwner(server, java.util.UUID.randomUUID());
                Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 10");
            })
            .check("owner: the one who set the bag down may use it", mc -> result.equals("true") ? null : result);
        clickBag(s, 0.3);
        s.waitTicks(5).check("owner: someone else cannot open it", mc -> !(mc.player.containerMenu instanceof BagMenu) ? null
                : "opened, ownerOnly=" + io.github.profetgit.profetsbackpack.Config.ownerOnly() + " creative=" + mc.player.isCreative()
                + " op=" + mc.getSingleplayerServer().getPlayerList().isOp(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().nameAndId()))
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .run(mc -> mc.options.keyShift.setDown(true)).waitTicks(5);
        clickBag(s, 0.3);
        s.run(mc -> mc.options.keyShift.setDown(false)).waitTicks(5)
            .server(server -> result = Bags.worn(Scenarios.sp(server)).isEmpty() + " " + server.overworld().getBlockState(new BlockPos(0, Scenarios.ground, Z)).is(Bags.block(Tier.IRON)))
            .check("owner: someone else cannot pick it up", mc -> result.equals("true true") ? null : result)
            .server(server -> Scenarios.command(server, "gamemode creative @p")).waitTicks(5);
        clickBag(s, 0.3);
        s.until("the bag screen", 60, mc -> mc.player.containerMenu instanceof BagMenu)
            .check("owner: a creative player may open it", mc -> null)
            .run(mc -> mc.player.closeContainer())
            .server(server -> Scenarios.command(server, "gamemode survival @p")).waitTicks(5)
            .server(server -> setOwnerOnly(false)).waitTicks(2);
        clickBag(s, 0.3);
        s.until("the bag screen", 60, mc -> mc.player.containerMenu instanceof BagMenu)
            .check("owner: with the option off everyone may open it", mc -> null)
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .server(server -> {
                setOwnerOnly(true);
                setOwner(server, Scenarios.sp(server).getUUID());
            }).waitTicks(2);
        clickBag(s, 0.3);
        s.until("the bag screen", 60, mc -> mc.player.containerMenu instanceof BagMenu)
            .check("owner: the owner may open it", mc -> null)
            .run(mc -> mc.player.closeContainer()).waitTicks(5)
            .server(server -> {
                setOwnerOnly(false);
                server.getWorldData().overworldData().setAllowCommands(true);
            });
    }
}
