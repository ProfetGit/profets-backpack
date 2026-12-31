package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Comp;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The scenes for 1.21.1 and 1.20.1: what a player does with a bag, checked the same way on every loader. */
final class OldScenarios {
    private OldScenarios() {}

    private static final String ALL = "bags=1 diamonds=5 apples=3";
    private static BlockPos placed;
    private static int ground;
    private static String result = "";

    static Script build() {
        Script s = new Script();
        s.run(mc -> TestCompat.createWorld(mc, "profets_backpacktest-" + System.currentTimeMillis()))
            .until("world to load", 2400, mc -> mc.player != null && mc.level != null && mc.screen == null)
            .waitTicks(40)
            .check("world loaded", mc -> mc.player.isAlive() ? null : "player not alive")
            .run(mc -> ground = mc.player.blockPosition().getY());
        String only = System.getProperty("profets_backpack.selftest.scene", "all");
        boolean all = only.equals("all");
        if (all || only.contains("smoke")) s.check("mod loaded", mc -> Bags.item(Tier.LEATHER) != null ? null : "no items").capture("smoke", 1).waitTicks(10);
        if (all || only.contains("tiers")) tiers(s);
        if (all || only.contains("wear")) wear(s);
        if (all || only.contains("place")) place(s);
        if (all || only.contains("lantern")) lantern(s);
        if (only.contains("sway")) {
            s.server(server -> {
                clean(server);
                command(server, "time set noon");
                command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            }).run(mc -> {
                mc.options.bobView().set(false);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }).waitTicks(20);
            SwayScene.sway(s, () -> ground, OldScenarios::command);
        }
        if (all || only.contains("hopper")) hopper(s);
        if (all || only.contains("magnet")) gadgets(s);
        if (all || only.contains("pack")) pack(s);
        if (all || only.contains("craft")) craft(s);
        if (all || only.contains("stand")) stand(s);
        if (all || only.contains("bedroll")) bedroll(s);
        if (all || only.contains("drawfail")) drawFail(s);
        if (all || only.contains("ui")) ui(s);
        if (all || only.contains("death")) death(s);
        if (all || only.contains("rejoin")) RejoinScene.rejoin(s);
        if (all || only.contains("glow")) glow(s);
        if (all || only.contains("mine")) night(s, () -> MineScene.mine(s, () -> ground, OldScenarios::command));
        if (only.contains("create")) night(s, () -> CreateScene.play(s, () -> ground, OldScenarios::command));
        if (only.contains("climb")) night(s, () -> MineScene.climb(s, () -> ground, OldScenarios::command));
        if (only.contains("trinkets") || only.contains("curios")) otherSlot(s);
        if (only.contains("jei")) JeiScene.jei(s, OldScenarios::openKey);
        return s;
    }

    // ------------------------------------------------------------ helpers

    private static ServerPlayer sp(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static ItemStack bag(Tier tier, Item... gadgets) {
        ItemStack bag = new ItemStack(Bags.item(tier));
        List<ItemStack> list = new ArrayList<>();
        for (Item gadget : gadgets) list.add(new ItemStack(gadget));
        if (!list.isEmpty()) Bags.GADGETS.set(bag, list);
        return bag;
    }

    /** Nothing carried or lying around, no old bags. */
    private static void clean(MinecraftServer server) {
        ServerLevel level = server.overworld();
        ServerPlayer p = sp(server);
        p.closeContainer();
        Bags.put(p, ItemStack.EMPTY);
        p.getInventory().clearContent();
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(ItemEntity::discard);
        for (int x = -10; x <= 10; x++) for (int z = -22; z <= 10; z++) {
            BlockPos pos = new BlockPos(x, ground, z);
            if (level.getBlockEntity(pos) instanceof BagBlockEntity) {
                level.removeBlockEntity(pos);
                level.removeBlock(pos, false);
            }
        }
        placed = null;
        command(server, "gamemode survival @p");
        command(server, "time set noon");
        command(server, "fill -10 " + (ground - 1) + " -22 10 " + (ground - 1) + " 10 minecraft:grass_block");
        command(server, "fill -10 " + ground + " -22 10 " + (ground + 6) + " 10 minecraft:air");
        command(server, "tp @p 0.5 " + ground + " 0.5 0 20");
    }

    private static void fresh(Script s) {
        s.server(server -> {
            clean(server);
            ItemStack bag = bag(Tier.LEATHER);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 5)));
            sp(server).getInventory().selected = 0;
            sp(server).getInventory().setItem(0, bag);
            sp(server).getInventory().setItem(8, new ItemStack(Items.APPLE, 3));
        }).run(mc -> mc.player.getInventory().selected = 0).waitTicks(20);
    }

    private static String count(MinecraftServer server) {
        ServerPlayer p = sp(server);
        ServerLevel level = server.overworld();
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) all.add(p.getInventory().getItem(i));
        all.add(Bags.worn(p));
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(e -> all.add(e.getItem()));
        if (placed != null && level.getBlockEntity(placed) instanceof BagBlockEntity bag) all.add(bag.bag());
        all.add(p.containerMenu.getCarried());
        int bags = 0, diamonds = 0, apples = 0;
        for (ItemStack stack : all) {
            List<ItemStack> with = new ArrayList<>();
            with.add(stack);
            if (Bags.isBag(stack)) {
                bags++;
                with.addAll(Comp.filled(Bags.CONTENTS, stack));
            }
            for (ItemStack item : with) {
                if (item.is(Items.DIAMOND)) diamonds += item.getCount();
                if (item.is(Items.APPLE)) apples += item.getCount();
            }
        }
        return "bags=" + bags + " diamonds=" + diamonds + " apples=" + apples;
    }

    private static void same(Script s, String name) {
        s.waitTicks(5).server(server -> result = count(server))
            .check(name + ": nothing lost or copied", mc -> result.equals(ALL) ? null : result);
    }

    private static void check(Script s, String name, String want, Function<MinecraftServer, Object> got) {
        s.server(server -> result = String.valueOf(got.apply(server))).check(name, mc -> result.equals(want) ? null : result + ", wanted " + want);
    }

    private static boolean worn(Minecraft mc) {
        return !Bags.worn(mc.player).isEmpty();
    }

    private static void sneak(Script s, boolean on) {
        s.run(mc -> mc.options.keyShift.setDown(on)).waitTicks(8);
    }

    private static void openKey(Script s) {
        s.run(mc -> KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_B))).waitTicks(10);
    }

    private static void wearFromHand(Script s) {
        s.run(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND)).until("the bag to be on the back", 100, OldScenarios::worn);
    }

    private static void use(Script s, java.util.function.Supplier<BlockPos> pos, double up) {
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atBottomCenterOf(pos.get()).add(0, up, 0), Direction.UP, pos.get(), false))).waitTicks(10);
    }

    private static void click(Script s, Function<BagMenu, Integer> slot, int button, ClickType type) {
        s.run(mc -> mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot.apply((BagMenu) mc.player.containerMenu), button, type, mc.player)).waitTicks(4);
    }

    /** The menu slot of one of the player's own hotbar or inventory slots. */
    private static int own(BagMenu menu, int slot) {
        int rows = menu.getRowCount() * 9;
        return slot < 9 ? rows + 27 + slot : rows + slot - 9;
    }

    private static BagMenu menu(MinecraftServer server) {
        return (BagMenu) sp(server).containerMenu;
    }

    private static int carried(ServerPlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    private static int inBag(ItemStack bag, Item item) {
        return Comp.filled(Bags.CONTENTS, bag).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void frames(Script s) {
        s.until("frames written", 600, mc -> !SelfTest.capturing());
    }

    // ------------------------------------------------------------ scenes

    /** Every tier in every colour, some with a lantern, seen from the front. */
    private static void tiers(Script s) {
        s.server(server -> {
            clean(server);
            command(server, "gamemode spectator @p");
            ServerLevel level = server.overworld();
            for (Tier tier : Tier.values()) for (int c = -1; c < 16; c++) {
                BlockPos pos = new BlockPos(c - 8, ground, -6 - tier.ordinal() * 4);
                level.setBlockAndUpdate(pos, Bags.block(tier).defaultBlockState().setValue(BagBlock.FACING, Direction.SOUTH));
                ItemStack bag = bag(tier);
                if (c >= 0) Bags.COLOR.set(bag, DyeColor.byId(c));
                if (Math.floorMod(c, 4) == 1) Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
                ((BagBlockEntity) level.getBlockEntity(pos)).put(bag, 0);
            }
        }).run(mc -> mc.options.hideGui = true);
        for (Tier tier : Tier.values()) {
            s.server(server -> command(server, "tp @p -0.5 " + (ground + 1) + " " + (-tier.ordinal() * 4) + " 180 28")).waitTicks(40)
                .capture("tiers-" + tier.id, 1).waitTicks(8);
        }
        s.run(mc -> mc.options.hideGui = false);
    }

    private static void wear(Script s) {
        fresh(s);
        s.capture("hand", 1).waitTicks(5);
        wearFromHand(s);
        same(s, "wear");
        s.run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture("wear-still", 1).waitTicks(5)
            .run(mc -> {
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
            })
            .capture("wear-run", 90).waitTicks(30)
            .run(mc -> mc.options.keyJump.setDown(true)).waitTicks(4)
            .run(mc -> mc.options.keyJump.setDown(false)).waitTicks(30)
            .run(mc -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
            });
        frames(s);
        // over a chestplate, crouched, dyed and with a lantern and a tool
        s.server(server -> {
            command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            sp(server).setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            ItemStack bag = bag(Tier.NETHERITE);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 5)));
            Bags.COLOR.set(bag, DyeColor.BLUE);
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
            Bags.put(sp(server), bag);
        }).waitTicks(30)
            .check("dress: the client sees the bag's lantern and tool", mc -> Bags.light(Bags.worn(mc.player)) == 15 && Bags.tool(Bags.worn(mc.player)).is(Items.IRON_PICKAXE) ? null : "missing")
            .capture("wear-armour", 1).waitTicks(5);
        sneak(s, true);
        s.waitTicks(10).capture("wear-sneak", 1).waitTicks(5);
        sneak(s, false);
        s.run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(20)
            .capture("wear-front", 1).waitTicks(5)
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void place(Script s) {
        fresh(s);
        wearFromHand(s);
        s.run(mc -> mc.player.setXRot(40)).waitTicks(5);
        sneak(s, true);
        openKey(s);
        sneak(s, false);
        s.waitTicks(20).run(mc -> placed = new BlockPos(0, ground, 1))
            .check("set down in front", mc -> mc.level.getBlockState(placed).is(Bags.block(Tier.LEATHER)) && !worn(mc) ? null
                : "block " + mc.level.getBlockState(placed) + " worn " + worn(mc));
        same(s, "set down");
        s.server(server -> sp(server).getInventory().selected = 3).run(mc -> mc.player.getInventory().selected = 3).capture("place-open", 60);
        use(s, () -> placed, 0.3);
        s.until("the screen", 100, mc -> mc.screen != null)
            .check("flap open", mc -> mc.level.getBlockState(placed).getValue(BagBlock.OPEN) ? null : "not open")
            .waitTicks(5).capture("place-screen", 1).waitTicks(5);
        click(s, menu -> own(menu, 8), 0, ClickType.QUICK_MOVE);
        s.waitTicks(5).check("apples go in", mc -> mc.player.containerMenu.getSlot(1).getItem().is(Items.APPLE) ? null : "slot 1 " + mc.player.containerMenu.getSlot(1).getItem());
        same(s, "apples in bag");
        click(s, menu -> 1, 0, ClickType.QUICK_MOVE);
        s.server(server -> sp(server).getInventory().setItem(7, bag(Tier.LEATHER))).waitTicks(10);
        click(s, menu -> own(menu, 7), 0, ClickType.QUICK_MOVE);
        s.waitTicks(5).check("no bag inside a bag", mc -> {
            for (int i = 0; i < 9; i++) if (Bags.isBag(mc.player.containerMenu.getSlot(i).getItem())) return "bag in slot " + i;
            return null;
        }).server(server -> sp(server).getInventory().setItem(7, ItemStack.EMPTY))
            .run(mc -> mc.player.closeContainer()).waitTicks(30)
            .check("flap closed", mc -> !mc.level.getBlockState(placed).getValue(BagBlock.OPEN) ? null : "still open");
        frames(s);
        sneak(s, true);
        use(s, () -> placed, 0.3);
        sneak(s, false);
        s.check("picked up", mc -> worn(mc) && mc.level.getBlockState(placed).isAir() ? null : "worn " + worn(mc));
        same(s, "pick up");
        sneak(s, true);
        openKey(s);
        sneak(s, false);
        s.server(server -> command(server, "tp @p 0.5 " + ground + " -7.5"))
            .server(server -> server.overworld().destroyBlock(placed, true)).waitTicks(5);
        same(s, "broken");
        s.server(server -> command(server, "summon tnt 0.5 " + ground + " 1.5")).waitTicks(110);
        same(s, "after TNT");
        s.capture("dropped", 1).waitTicks(5);
        offHand(s);
    }

    /** A real sneaking right-click on a set-down bag with something in one hand, held for longer than a tap. */
    private static void sneakHold(Script s, Item main, Item off) {
        sneak(s, false);
        fresh(s);
        wearFromHand(s);
        s.run(mc -> mc.player.setXRot(40)).waitTicks(5);
        sneak(s, true);
        openKey(s);
        sneak(s, false);
        s.waitTicks(20).server(server -> {
            placed = new BlockPos(0, ground, 1);
            command(server, "tp @p 0.5 " + ground + " -0.5 0 27");
            ServerPlayer p = sp(server);
            p.getInventory().clearContent();
            p.getInventory().selected = 0;
            if (main != Items.AIR) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(main, 5));
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(off, off == Items.SHIELD || off == Items.AIR ? 1 : 5));
        }).run(mc -> mc.player.getInventory().selected = 0);
        sneak(s, true);
        s.waitTicks(10).check("looking at the bag", mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(placed)
            ? null : "looking at " + mc.hitResult.getLocation())
            .run(mc -> {
                mc.options.keyUse.setDown(true);
                KeyMapping.click(mc.options.keyUse.getDefaultKey());
            }).waitTicks(14);
    }

    private static void letGo(Script s) {
        s.run(mc -> mc.options.keyUse.setDown(false)).waitTicks(5);
        sneak(s, false);
    }

    private static int torches(MinecraftServer server) {
        return (int) BlockPos.betweenClosedStream(-3, ground, -2, 3, ground + 2, 4)
            .filter(pos -> server.overworld().getBlockState(pos).is(Blocks.TORCH) || server.overworld().getBlockState(pos).is(Blocks.WALL_TORCH)).count();
    }

    private static void offHand(Script s) {
        sneakHold(s, Items.AIR, Items.SHIELD);
        s.check("shield in the other hand picks the bag up", mc -> worn(mc) && mc.level.getBlockState(placed).isAir() ? null : "worn " + worn(mc))
            .check("and the shield is not raised", mc -> !mc.player.isUsingItem() ? null : "using " + mc.player.getUseItem());
        check(s, "the server sees no shield up", "false", server -> sp(server).isUsingItem());
        letGo(s);
        sneakHold(s, Items.AIR, Items.TORCH);
        s.check("torches in the other hand: the bag is picked up", mc -> worn(mc) && mc.level.getBlockState(placed).isAir() ? null : "worn " + worn(mc));
        check(s, "no torch placed, none used", "0 5", server -> torches(server) + " " + sp(server).getOffhandItem().getCount());
        letGo(s);
        sneakHold(s, Items.STONE, Items.AIR);
        s.check("a block in the main hand leaves the bag standing", mc -> !worn(mc) && !mc.level.getBlockState(placed).isAir() ? null : "worn " + worn(mc));
        check(s, "and is placed", "true", server -> sp(server).getMainHandItem().getCount() < 5);
        letGo(s);
    }

    private static void lantern(Script s) {
        s.server(server -> {
            clean(server);
            command(server, "time set midnight");
            command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            ItemStack bag = bag(Tier.IRON);
            Bags.COLOR.set(bag, DyeColor.RED);
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(sp(server), bag);
        }).waitTicks(40)
            .check("lantern: the ground around the wearer is lit", mc -> {
                int light = LanternLight.light(mc.player.blockPosition(), 0) & 0xFF;
                return light >= 12 * 16 ? null : "light " + light;
            })
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture("lantern-still", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true)).capture("lantern-walk", 90).waitTicks(60)
            .run(mc -> mc.options.keyUp.setDown(false)).waitTicks(30);
        frames(s);
        s.run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON))
            .server(server -> Bags.put(sp(server), ItemStack.EMPTY)).waitTicks(20)
            .check("lantern: dark again without the bag", mc -> {
                int light = LanternLight.light(mc.player.blockPosition(), 0) & 0xFF;
                return light == 0 ? null : "light " + light;
            });
    }

    /** At night with the lantern on: smooth light drawn by the graphics card, no light blocks; a shader pack or the fallback on request. */
    private static void glow(Script s) {
        s.server(server -> {
            clean(server);
            command(server, "gamerule doDaylightCycle false");
            command(server, "time set midnight");
            command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            command(server, "fill 4 " + ground + " 8 4 " + (ground + 3) + " 14 minecraft:stone");
            command(server, "summon pig 3 " + ground + " 6 {NoAI:1b}");
            ItemStack bag = bag(Tier.IRON);
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(sp(server), bag);
        }).run(mc -> {
            mc.options.hideGui = true;
            mc.options.bobView().set(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }).waitTicks(60).check("glow: light drawn as expected", mc -> {
            String pack = System.getProperty("profets_backpack.selftest.light", "gpu");
            int want = pack.equals("gpu") ? 0 : pack.equals("held") ? 2 : 3;
            boolean block = mc.level.getBlockState(mc.player.blockPosition().above()).is(net.minecraft.world.level.block.Blocks.LIGHT);
            return LanternLight.mode() == want && LanternLight.onGpu() == (want == 0) && block == (want == 3) ? null
                : "mode " + LanternLight.mode() + ", gpu " + LanternLight.onGpu() + ", light block " + block;
        }).capture("glow-still", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(5).capture("glow-walk", 150).waitTicks(50);
        frames(s);
        s.run(mc -> {
            mc.options.keyUp.setDown(false);
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }).server(server -> {
            command(server, "kill @e[type=pig]");
            clean(server);
        }).waitTicks(10);
    }

    /** At midnight, with a shining bag on the back. */
    private static void night(Script s, Runnable scene) {
        s.server(server -> {
            clean(server);
            command(server, "gamerule doDaylightCycle false");
            command(server, "time set midnight");
            ItemStack bag = bag(Tier.IRON);
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(sp(server), bag);
        }).run(mc -> {
            mc.options.hideGui = true;
            mc.options.bobView().set(false);
        });
        scene.run();
        s.run(mc -> mc.options.hideGui = false).server(OldScenarios::clean).waitTicks(10);
    }

    /** With Trinkets or Curios in: the bag sits in its back slot and works from there. Run with that addon. */
    private static void otherSlot(Script s) {
        fresh(s);
        check(s, "other slot: there is one", "true", server -> Bags.slotElsewhere(sp(server)));
        wearFromHand(s);
        check(s, "other slot: using the bag puts it there", "true/true/true", server -> {
            ServerPlayer p = sp(server);
            return Bags.isBag(Bags.worn(p)) + "/" + io.github.profetgit.profetsbackpack.platform.Platform.get().back().get(p).isEmpty() + "/" + p.getMainHandItem().isEmpty();
        });
        same(s, "other slot: wearing");
        openKey(s);
        s.check("other slot: the key opens it", mc -> mc.player.containerMenu instanceof BagMenu menu && menu.getSlot(0).getItem().is(Items.DIAMOND) ? null : "not open");
        click(s, menu -> 0, 0, ClickType.QUICK_MOVE);
        s.run(mc -> mc.player.closeContainer()).waitTicks(5);
        check(s, "other slot: taking things out is kept", "5/0", server -> carried(sp(server), Items.DIAMOND) + "/" + Comp.filled(Bags.CONTENTS, Bags.worn(sp(server))).size());
        s.check("other slot: the client knows too", mc -> Comp.filled(Bags.CONTENTS, Bags.worn(mc.player)).isEmpty() ? null : "old contents")
            .run(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))).waitTicks(10).capture("otherslot-inventory", 1).waitTicks(4)
            .run(mc -> mc.setScreen(null)).waitTicks(4)
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(10).capture("otherslot-worn", 1).waitTicks(4)
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        kill(s);
        same(s, "other slot: death");
        s.check("other slot: back empty after death", mc -> !worn(mc) ? null : "still worn");
    }

    /** A bag whose drawing throws, swallowed further out as another mod might: the inventory and the world stay whole. */
    private static void drawFail(Script s) {
        fresh(s);
        wearFromHand(s);
        look(s, "drawfail-real");
        s.server(server -> {
            clean(server);
            Bags.put(sp(server), shining(true));
            sp(server).getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
            sp(server).getInventory().setItem(8, new ItemStack(Items.APPLE, 3));
        }).waitTicks(20);
        look(s, "drawfail-own-slot");
        s.run(DrawFail::install);
        broken(s, "bag", "textures/entity/iron", true);
        broken(s, "lantern", "lantern_chain", true);
        broken(s, "tool", "atlas/blocks", false);
        s.run(mc -> DrawFail.fault = null).check("drawfail: armour stand, item and set-down bag leave the pose as found", DrawFail::others);
    }

    private static ItemStack shining(boolean lantern) {
        ItemStack bag = bag(Tier.IRON);
        if (lantern) Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
        Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
        return bag;
    }

    /** The inventory, then the wearer from behind. */
    private static void look(Script s, String name) {
        s.run(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))).waitTicks(10)
            .capture(name + "-inventory", 1).waitTicks(4);
        frames(s);
        s.run(mc -> mc.setScreen(null)).waitTicks(4)
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture(name + "-world", 1).waitTicks(4)
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        frames(s);
    }

    private static void broken(Script s, String what, String type, boolean lantern) {
        s.server(server -> Bags.put(sp(server), shining(lantern))).waitTicks(20).run(mc -> DrawFail.start(type));
        s.run(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))).waitTicks(10)
            .capture("drawfail-" + what + "-inventory", 1).waitTicks(4);
        frames(s);
        s.check("drawfail " + what + ": the fault happened", mc -> DrawFail.thrown > 0 ? null : "nothing thrown")
            .check("drawfail " + what + ": pose as found after the inventory portrait", mc -> !DrawFail.leaked ? null : "pose left behind")
            .run(mc -> mc.setScreen(null)).waitTicks(4)
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture("drawfail-" + what + "-world", 1).waitTicks(4)
            .check("drawfail " + what + ": third person goes on", mc -> !DrawFail.leaked ? null : "pose left behind");
        if (!what.equals("bag")) s.check("drawfail " + what + ": the rest of the bag is still drawn", mc -> DrawFail.after > 0 ? null : "nothing drawn after the fault");
        s.run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        frames(s);
    }

    private static void hopper(Script s) {
        s.server(server -> {
            clean(server);
            ServerLevel level = server.overworld();
            BlockPos pos = new BlockPos(0, ground, 4);
            level.setBlockAndUpdate(pos, Bags.block(Tier.IRON).defaultBlockState());
            ((BagBlockEntity) level.getBlockEntity(pos)).put(bag(Tier.IRON), 0);
            level.setBlockAndUpdate(pos.above(), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState());
            ((net.minecraft.world.Container) level.getBlockEntity(pos.above())).setItem(0, new ItemStack(Items.COBBLESTONE, 3));
        }).waitTicks(60);
        check(s, "hopper filled the bag", "3", server -> inBag(((BagBlockEntity) server.overworld().getBlockEntity(new BlockPos(0, ground, 4))).bag(), Items.COBBLESTONE));
    }

    private static void gadgets(Script s) {
        s.server(server -> {
            clean(server);
            Bags.put(sp(server), bag(Tier.NETHERITE, Gadgets.MAGNET));
            server.overworld().addFreshEntity(new ItemEntity(server.overworld(), 4.5, ground + 0.25, 0.5, new ItemStack(Items.EMERALD, 2)));
        }).waitTicks(60);
        check(s, "magnet pulls an item in", "2", server -> carried(sp(server), Items.EMERALD) + inBag(Bags.worn(sp(server)), Items.EMERALD));
        s.server(server -> {
            clean(server);
            Bags.put(sp(server), bag(Tier.LEATHER));
            for (int i = 0; i < 36; i++) sp(server).getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            server.overworld().addFreshEntity(new ItemEntity(server.overworld(), 0.5, ground + 0.25, 0.5, new ItemStack(Items.APPLE, 5)));
        }).waitTicks(50);
        check(s, "overflow: a full inventory sends pickups to the bag", "5", server -> inBag(Bags.worn(sp(server)), Items.APPLE));
        s.server(server -> {
            clean(server);
            ItemStack bag = bag(Tier.NETHERITE, Gadgets.REFILL);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.STONE, 40)));
            Bags.put(sp(server), bag);
            sp(server).getInventory().selected = 0;
            sp(server).getInventory().setItem(0, new ItemStack(Items.STONE, 1));
        }).run(mc -> mc.player.getInventory().selected = 0).waitTicks(10);
        use(s, () -> new BlockPos(0, ground - 1, 2), 1);
        s.waitTicks(20);
        check(s, "refill puts more in the hand", "true", server -> sp(server).getMainHandItem().is(Items.STONE) && sp(server).getMainHandItem().getCount() > 1);
        s.server(server -> {
            clean(server);
            ItemStack bag = bag(Tier.IRON, Gadgets.SNACK);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.BREAD, 3)));
            Bags.put(sp(server), bag);
            command(server, "difficulty easy");
            sp(server).getFoodData().setFoodLevel(8);
            sp(server).getFoodData().setSaturation(0);
        }).waitTicks(120);
        check(s, "snack feeds the hungry", "true", server -> sp(server).getFoodData().getFoodLevel() > 8 && inBag(Bags.worn(sp(server)), Items.BREAD) < 3);
        s.server(server -> command(server, "difficulty peaceful"));
    }

    private static void pack(Script s) {
        s.server(server -> {
            clean(server);
            Bags.put(sp(server), bag(Tier.NETHERITE, Gadgets.POCKETS));
            for (int i = 0; i < 6; i++) sp(server).getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            sp(server).getInventory().setItem(7, new ItemStack(Items.ENDER_PEARL, 16));
        }).waitTicks(10);
        openKey(s);
        s.until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu);
        for (int i = 0; i < 6; i++) {
            int at = i;
            click(s, menu -> own(menu, at), 0, ClickType.QUICK_MOVE);
        }
        check(s, "pack: six stacks fill one slot to 256 and the next to 128", "256/128", server -> menu(server).getSlot(0).getItem().getCount() + "/" + menu(server).getSlot(1).getItem().getCount());
        s.check("pack: the screen shows the same", mc -> mc.player.containerMenu.getSlot(0).getItem().getCount() == 256 ? null : "" + mc.player.containerMenu.getSlot(0).getItem());
        s.capture("pack-screen", 1).waitTicks(5);
        click(s, menu -> 0, 0, ClickType.PICKUP);
        check(s, "pack: a click takes one normal stack", "64/192", server -> menu(server).getCarried().getCount() + "/" + menu(server).getSlot(0).getItem().getCount());
        click(s, menu -> 0, 0, ClickType.PICKUP);
        check(s, "pack: and puts it back", "0/256", server -> menu(server).getCarried().getCount() + "/" + menu(server).getSlot(0).getItem().getCount());
        click(s, menu -> 0, 7, ClickType.SWAP);
        check(s, "pack: a number key with something else there does nothing", "16/256", server -> sp(server).getInventory().getItem(7).getCount() + "/" + menu(server).getSlot(0).getItem().getCount());
        click(s, menu -> 0, 0, ClickType.QUICK_MOVE);
        check(s, "pack: nothing lost or doubled by shift-click", "384", server ->
            carried(sp(server), Items.COBBLESTONE) + menu(server).getSlot(0).getItem().getCount() + menu(server).getSlot(1).getItem().getCount());
        s.run(mc -> mc.player.closeContainer()).waitTicks(10);
        check(s, "pack: the big stack is still there after closing", "384", server -> {
            ItemStack bag = Bags.worn(sp(server));
            int extra = Bags.EXTRA.getOr(bag, List.of()).stream().mapToInt(Integer::intValue).sum();
            return carried(sp(server), Items.COBBLESTONE) + inBag(bag, Items.COBBLESTONE) + extra;
        });
    }

    /** The iron upgrade and a dye keep what is inside; every recipe is there. */
    private static void craft(Script s) {
        s.server(OldScenarios::clean);
        for (String id : List.of("leather_backpack", "magnet", "refill", "bedroll", "snack", "crafting", "pockets", "void", "netherite_backpack"))
            check(s, "recipe " + id, "true", server -> server.getRecipeManager().byKey(io.github.profetgit.profetsbackpack.ProfetsBackpack.id(id)).isPresent());
        s.server(server -> {
            ItemStack bag = bag(Tier.LEATHER);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 5)));
            Bags.COLOR.set(bag, DyeColor.RED);
            List<ItemStack> grid = new ArrayList<>();
            for (int i = 0; i < 9; i++) grid.add(i == 4 ? bag : new ItemStack(Items.IRON_INGOT));
            result = made(server, grid);
        }).check("craft: iron upgrade keeps contents and colour", mc -> result.equals("iron_backpack 5 red") ? null : result);
        s.server(server -> {
            ItemStack bag = bag(Tier.IRON);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 5)));
            List<ItemStack> grid = new ArrayList<>(List.of(bag, new ItemStack(Items.BLUE_DYE)));
            while (grid.size() < 9) grid.add(ItemStack.EMPTY);
            result = made(server, grid);
        }).check("craft: a dye keeps contents", mc -> result.equals("iron_backpack 5 blue") ? null : result);
    }

    private static String made(MinecraftServer server, List<ItemStack> grid) {
        var level = server.overworld();
//? if >=1.21 {
        var in = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
        ItemStack out = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, in, level)
            .map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
//?} else {
/*        var in = new net.minecraft.world.inventory.TransientCraftingContainer(new BagMenu(0, sp(server).getInventory(), 0 | 1 << 4), 3, 3);
        for (int i = 0; i < 9; i++) in.setItem(i, grid.get(i));
        ItemStack out = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, in, level)
            .map(r -> r.assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
*///?}
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(out.getItem()).getPath();
        return id + " " + inBag(out, Items.DIAMOND) + " " + (Bags.color(out) == null ? "green" : Bags.color(out).getSerializedName());
    }

    private static void stand(Script s) {
        s.server(server -> {
            clean(server);
            command(server, "kill @e[type=armor_stand]");
            command(server, "summon armor_stand 0.5 " + ground + " 3.5 {Rotation:[0f,0f]}");
            sp(server).getInventory().selected = 0;
            ItemStack bag = bag(Tier.IRON);
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            sp(server).getInventory().setItem(0, bag);
        }).run(mc -> mc.player.getInventory().selected = 0).waitTicks(20)
            .run(mc -> mc.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, mc.player.getBoundingBox().inflate(8)).stream().findFirst()
                .ifPresent(e -> mc.gameMode.interactAt(mc.player, e, new net.minecraft.world.phys.EntityHitResult(e, e.position().add(0, 1.2, 0)), InteractionHand.MAIN_HAND)))
            .waitTicks(10);
        check(s, "stand: the bag hangs on the armour stand", "true/true", server -> server.overworld().getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class,
            sp(server).getBoundingBox().inflate(8)).stream().anyMatch(e -> Bags.isBag(Bags.worn(e))) + "/" + sp(server).getMainHandItem().isEmpty());
        s.check("stand: the client sees it", mc -> mc.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class,
            mc.player.getBoundingBox().inflate(8)).stream().anyMatch(e -> Bags.isBag(Bags.worn(e))) ? null : "empty")
            .waitTicks(10).capture("stand", 1).waitTicks(5)
            .server(server -> command(server, "kill @e[type=armor_stand]")).waitTicks(10);
        check(s, "stand: broken, the bag drops", "1", server -> server.overworld().getEntitiesOfClass(ItemEntity.class, sp(server).getBoundingBox().inflate(16)).stream().filter(e -> Bags.isBag(e.getItem())).count());
    }

    private static void bedroll(Script s) {
        BlockPos[] at = new BlockPos[1];
        s.server(server -> {
            clean(server);
            ServerLevel level = server.overworld();
            at[0] = new BlockPos(0, ground, 3);
            level.setBlockAndUpdate(at[0], Bags.block(Tier.IRON).defaultBlockState().setValue(BagBlock.FACING, Direction.NORTH));
            ((BagBlockEntity) level.getBlockEntity(at[0])).put(bag(Tier.IRON, Gadgets.BEDROLL), 0);
        }).waitTicks(10);
        roll(s, at);
        check(s, "bedroll: refused in daylight", "false", server -> sp(server).isSleeping());
        s.run(mc -> mc.player.closeContainer()).waitTicks(5);
        s.server(server -> command(server, "time set 14000")).waitTicks(10)
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(10);
        roll(s, at);
        s.capture("bedroll-sleep", 60).waitTicks(35);
        check(s, "bedroll: right-click on the roll at night makes the player sleep", "true", server -> sp(server).isSleeping());
        s.check("bedroll: the client sees the sleeper", mc -> mc.player.isSleeping() ? null : "client not sleeping")
            .server(server -> command(server, "summon armor_stand 2.6 " + ground + " 4.2 {Invisible:1b,NoGravity:1b,Rotation:[125f,38f]}"))
            .server(server -> command(server, "effect give @p night_vision 60 0 true")).waitTicks(5)
            .run(mc -> mc.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, mc.player.getBoundingBox().inflate(8)).stream().findFirst().ifPresent(mc::setCameraEntity))
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON)).waitTicks(4)
            .capture("bedroll-lying", 1).waitTicks(3)
            .run(mc -> mc.setCameraEntity(mc.player));
        check(s, "bedroll: the sleeper lies on the ground beside the bag", "true", server -> sp(server).getY() < ground + 0.6 && sp(server).getZ() < at[0].getZ() + 0.4);
        s.until("night skipped and the sleeper woken", 400, mc -> !mc.player.isSleeping()).waitTicks(30);
        check(s, "bedroll: morning, rolled up again, the respawn point unchanged", "true/false/null", server -> (server.overworld().getDayTime() % 24000 < 12000) + "/"
            + ((BagBlockEntity) server.overworld().getBlockEntity(at[0])).matOut() + "/" + sp(server).getRespawnPosition());
        frames(s);
        s.server(server -> {
            command(server, "kill @e[type=armor_stand]");
            command(server, "effect clear @p");
        }).run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void roll(Script s, BlockPos[] at) {
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atBottomCenterOf(at[0]).add(0, 0.62 * Tier.SIZE, 0), Direction.NORTH, at[0], false))).waitTicks(10);
    }

    /** The back slot in the inventory and the bag screen with everything in it. */
    private static void ui(Script s) {
        s.server(server -> {
            clean(server);
            ItemStack bag = bag(Tier.NETHERITE, Gadgets.MAGNET, Gadgets.CRAFTING, Gadgets.VOID, Gadgets.SNACK);
            Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.OAK_LOG, 30)));
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(sp(server), bag);
            for (int t = 0; t < 3; t++) {
                ItemStack each = bag(Tier.values()[t]);
                if (t > 0) Bags.COLOR.set(each, DyeColor.byId(10 + t));
                sp(server).getInventory().setItem(t, each);
            }
            sp(server).getInventory().setItem(3, new ItemStack(Gadgets.MAGNET));
            sp(server).getInventory().setItem(4, new ItemStack(Gadgets.BEDROLL));
        }).waitTicks(20).capture("ui-hotbar", 1).waitTicks(5)
            .run(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))).waitTicks(10)
            .capture("ui-inventory", 1).waitTicks(5)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        openKey(s);
        s.until("the bag screen", 100, mc -> mc.player.containerMenu instanceof BagMenu).waitTicks(5)
            .capture("ui-bag", 1).waitTicks(5);
        click(s, menu -> 1, 0, ClickType.PICKUP);
        s.run(mc -> {
            BagMenu menu = (BagMenu) mc.player.containerMenu;
            for (int i = 0; i < menu.slots.size(); i++) if (menu.getSlot(i).x == BagMenu.CRAFT_X && menu.getSlot(i).y == BagMenu.CRAFT_Y)
                mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 1, ClickType.PICKUP, mc.player);
        }).waitTicks(10)
            .check("ui: the grid on the bag makes planks", mc -> mc.player.containerMenu.slots.stream().anyMatch(slot -> slot.getItem().is(Items.OAK_PLANKS)) ? null : "no result")
            .capture("ui-craft", 1).waitTicks(5)
            .run(mc -> mc.player.closeContainer()).waitTicks(10);
        check(s, "ui: the logs come back", "30", server -> carried(sp(server), Items.OAK_LOG) + inBag(Bags.worn(sp(server)), Items.OAK_LOG));
        s.server(server -> command(server, "gamemode creative @p")).waitTicks(10)
            .run(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))).waitTicks(20)
            .capture("ui-creative", 1).waitTicks(5)
            .run(mc -> mc.player.closeContainer()).server(server -> command(server, "gamemode survival @p")).waitTicks(5);
    }

    private static void death(Script s) {
        fresh(s);
        wearFromHand(s);
        kill(s);
        s.check("back empty after death", mc -> !worn(mc) ? null : "still worn");
        same(s, "death");
        fresh(s);
        wearFromHand(s);
        s.server(server -> command(server, "gamerule keepInventory true"));
        kill(s);
        s.check("keepInventory: still worn", mc -> worn(mc) ? null : "not worn");
        same(s, "keepInventory death");
        s.server(server -> {
            command(server, "gamerule keepInventory false");
            command(server, "tp @p 0.5 -200 0.5");
        }).until("void death", 400, mc -> !mc.player.isAlive());
        respawn(s);
        s.check("void: still worn", mc -> worn(mc) ? null : "not worn").server(server -> result = count(server))
            .check("void: bag and contents kept", mc -> result.startsWith("bags=1 diamonds=5") ? null : result);
    }

    private static void kill(Script s) {
        s.server(server -> command(server, "kill @p")).until("death", 200, mc -> !mc.player.isAlive());
        respawn(s);
    }

    private static void respawn(Script s) {
        s.waitTicks(30).run(mc -> mc.player.respawn())
            .until("respawn", 400, mc -> mc.player.isAlive() && mc.screen == null)
            .server(server -> command(server, "tp @p 0.5 " + ground + " 0.5 0 20")).waitTicks(2);
    }
}
