package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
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
import net.minecraft.client.gui.components.AbstractWidget;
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

/** Scenes for the inventory button, the bedroll, cauldron washing and the owner lock. */
final class ExtraScenes {
    private ExtraScenes() {}

    private static String result = "";

    private static ItemStack stocked() {
        ItemStack bag = new ItemStack(Bags.item(Tier.IRON));
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5))));
        bag.set(Bags.GADGETS, ItemContainerContents.fromItems(List.of(new ItemStack(Gadgets.MAGNET))));
        return bag;
    }

    private static void clean(MinecraftServer server) {
        ServerPlayer p = Scenarios.sp(server);
        ServerLevel level = server.overworld();
        p.closeContainer();
        p.removeAttached(Bags.BACK);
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

    private static void click(Minecraft mc, int button, int modifiers) {
        for (var widget : Screens.getWidgets(mc.gui.screen())) {
            if (widget instanceof AbstractWidget w && w.getClass().getSimpleName().equals("BagButton")) {
                double x = w.getX() + w.getWidth() / 2.0, y = w.getY() + w.getHeight() / 2.0;
                mc.gui.screen().mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(button, modifiers)), false);
                return;
            }
        }
        throw new IllegalStateException("no bag button on " + mc.gui.screen());
    }

    private static void inventory(Script s) {
        s.run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))).waitTicks(10);
    }

    static void button(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.sp(server).setAttached(Bags.BACK, stocked());
            Scenarios.sp(server).getInventory().setItem(8, new ItemStack(Items.APPLE, 3));
        }).waitTicks(10);
        inventory(s);
        s.capture("button-worn", 3).waitTicks(6)
            .run(mc -> click(mc, InputConstants.MOUSE_BUTTON_LEFT, 0))
            .until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu).waitTicks(5)
            .check("button: a plain click opens the worn bag", mc -> mc.player.containerMenu instanceof BagMenu menu
                && menu.getSlot(0).getItem().is(Items.DIAMOND) ? null : "no bag menu with the diamonds")
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        inventory(s);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 1));
        }).waitTicks(5)
            .run(mc -> click(mc, InputConstants.MOUSE_BUTTON_LEFT, 1)).waitTicks(10)
            .server(server -> result = Bags.worn(Scenarios.sp(server)).isEmpty() ? "taken off" : "kept")
            .check("button: shift-click with a full inventory keeps the bag on", mc -> result.equals("kept") ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.DIRT)) p.getInventory().setItem(i, ItemStack.EMPTY);
            }).waitTicks(5)
            .run(mc -> click(mc, InputConstants.MOUSE_BUTTON_LEFT, 1)).waitTicks(10)
            .server(server -> result = Bags.worn(Scenarios.sp(server)).isEmpty() + " " + tally(server))
            .check("button: shift-click takes the bag off, contents unchanged", mc -> result.equals("true " + BAG + "") ? null : result)
            .run(mc -> click(mc, InputConstants.MOUSE_BUTTON_LEFT, 0)).waitTicks(10)
            .server(server -> result = Bags.worn(Scenarios.sp(server)).isEmpty() + " " + tally(server))
            .check("button: nothing worn and an empty cursor does nothing", mc -> result.equals("true " + BAG) && !(mc.player.containerMenu instanceof BagMenu) ? null : result)
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                for (int i = 0; i < 36; i++) {
                    if (Bags.isBag(p.getInventory().getItem(i))) {
                        p.inventoryMenu.setCarried(p.getInventory().getItem(i));
                        p.getInventory().setItem(i, ItemStack.EMPTY);
                    }
                }
                p.inventoryMenu.sendAllDataToRemote();
            }).waitTicks(5)
            .run(mc -> click(mc, InputConstants.MOUSE_BUTTON_LEFT, 0)).waitTicks(10)
            .server(server -> result = Bags.worn(Scenarios.sp(server)).isEmpty() + " " + Scenarios.sp(server).inventoryMenu.getCarried().isEmpty() + " " + tally(server))
            .check("button: a cursor bag goes on the back, moved not copied", mc -> result.equals("false true " + BAG) ? null : result)
            .run(mc -> mc.gui.setScreen(null)).waitTicks(5);
    }

    // ------------------------------------------------------------ bedroll

    private static final int Z = 2;

    private static void roll(Script s, double fy) {
        s.run(mc -> {
            BlockPos pos = new BlockPos(0, Scenarios.ground, Z);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0.5, Scenarios.ground + fy, Z + 0.5), Direction.UP, pos, false));
        }).waitTicks(10);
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
        bag.set(Bags.GADGETS, ItemContainerContents.fromItems(List.of(new ItemStack(Gadgets.BEDROLL))));
        p.setAttached(Bags.BACK, bag);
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
                    bag.set(Bags.GADGETS, ItemContainerContents.fromItems(List.of(new ItemStack(Gadgets.BEDROLL))));
                }
                Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 15");
            }).waitTicks(10);
        roll(s, 0.62);
        s.server(server -> result = sleeping(server))
            .check("bedroll: refused in daylight", mc -> result.equals("false") ? null : "slept at noon");
        s.server(server -> Scenarios.command(server, "time set 14000")).waitTicks(5);
        roll(s, 0.2);
        s.until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu)
            .check("bedroll: a click on the bag body opens it, not the bed", mc -> !mc.player.isSleeping() ? null : "slept")
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(7, Scenarios.ground, 7), 0, 0), false), false);
            respawn = p.getRespawnConfig();
        }).run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(10);
        roll(s, 0.62);
        s.capture("bedroll-sleep", 90)
            .server(server -> result = sleeping(server))
            .check("bedroll: right-click on the roll at night makes the player sleep", mc -> result.equals("true") ? null : "not sleeping")
            .check("bedroll: the client sees the sleeper", mc -> mc.player.isSleeping() ? null : "client not sleeping")
            .server(server -> result = (Scenarios.sp(server).getRespawnConfig() == null ? "null" : Scenarios.sp(server).getRespawnConfig().toString()))
            .check("bedroll: the respawn point is unchanged", mc -> result.equals(respawn.toString()) ? null : result + " vs " + respawn)
            .until("night skipped and the sleeper woken", 400, mc -> !mc.player.isSleeping())
            .server(server -> result = server.overworld().isDarkOutside() + " " + Scenarios.sp(server).isSleeping())
            .check("bedroll: the night is skipped and the player is up", mc -> result.equals("false false") ? null : result)
            .server(server -> result = Scenarios.sp(server).getRespawnConfig().toString())
            .check("bedroll: the respawn point is still unchanged after waking", mc -> result.equals(respawn.toString()) ? null : result)
            .until("capture", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON))
            .server(server -> {
                Scenarios.command(server, "time set 14000");
                Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 15");
            }).waitTicks(10);
        roll(s, 0.62);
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

    // ------------------------------------------------------------ washing

    static void wash(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.command(server, "fill -10 " + (Scenarios.ground - 1) + " -10 10 " + (Scenarios.ground - 1) + " 10 minecraft:stone");
            Scenarios.command(server, "fill -10 " + Scenarios.ground + " -10 10 " + (Scenarios.ground + 6) + " 10 minecraft:air");
            Scenarios.command(server, "setblock 0 " + Scenarios.ground + " " + Z + " minecraft:water_cauldron[level=3]");
            ItemStack bag = stocked();
            bag.set(Bags.COLOR, net.minecraft.world.item.DyeColor.RED);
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
                result = bag.has(Bags.COLOR) + " " + tally(server) + " " + state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL);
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
            java.nio.file.Files.writeString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("profets_backpack_server.json"),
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
            Scenarios.sp(server).setAttached(Bags.BACK, stocked());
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
