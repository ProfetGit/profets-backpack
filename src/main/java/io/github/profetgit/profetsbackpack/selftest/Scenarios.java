package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.Swing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class Scenarios {
    private Scenarios() {}

    /** The bag holds 5 diamonds; 3 apples are loose in the inventory. Every count must stay like this. */
    private static final String ALL = "bags=1 diamonds=5 apples=3";

    private static BlockPos placed;
    static int ground;
    private static final float[] peak = new float[3];
    private static String counted = "";

    static Script build() {
        Script s = new Script();
        String scene = System.getProperty("profets_backpack.selftest.scene", "all");
        if (scene.equals("mp-host")) return host(s);
        if (scene.equals("mp-guest")) return guest(s);
//? if fabric && >=26.4 {
        if (scene.startsWith("film-")) return PageFilm.build(s, scene);
//?}
        s.run(mc -> TestCompat.createWorld(mc, "profets_backpacktest-" + System.currentTimeMillis()))
            .until("world to load", 2400, mc -> mc.player != null && mc.level != null && mc.gui.screen() == null)
            .waitTicks(40)
            .check("world loaded", mc -> mc.player.isAlive() ? null : "player not alive")
            .run(mc -> ground = mc.player.blockPosition().getY());
        String only = System.getProperty("profets_backpack.selftest.scene", "all");
//? if >=26.1 {
        if (only.equals("moves-look")) MoveScenes.look(s);
        if (only.equals("moves-film")) MoveScenes.film(s);
        if (only.equals("moves-held")) MoveScenes.held(s);
        if (only.startsWith("moves-")) return s;
//?}
        if (only.equals("all") || only.contains("smoke")) smoke(s);
        if (only.equals("all") || only.contains("wear")) wear(s);
        if (only.equals("all") || only.contains("place")) place(s);
        if (only.equals("all") || only.contains("death")) death(s);
        if (only.contains("tiers")) tiers(s);
        if (only.contains("lantern")) lantern(s);
//? if >=26.1 {
        if (only.contains("swing")) LanternScenes.swing(s);
        if (only.contains("sway")) {
            LanternScenes.wear(s, "noon");
            SwayScene.sway(s, () -> ground, Scenarios::command);
        }
        if (only.contains("glow")) LanternScenes.glow(s);
        if (only.contains("lamps")) LanternScenes.lamps(s);
        if (only.contains("mine")) LanternScenes.mine(s);
        if (only.contains("climb")) LanternScenes.climb(s);
        if (only.contains("inhand")) LanternScenes.inhand(s);
        if (only.contains("moves")) MoveScenes.moves(s);
//?}
        if (only.contains("armour")) armour(s);
        if (only.contains("hopper")) hopper(s);
        if (only.contains("magnet")) GadgetScenes.magnet(s);
        if (only.contains("overflow")) GadgetScenes.overflow(s);
        if (only.contains("onebag")) GadgetScenes.onebag(s);
        if (only.contains("snack")) GadgetScenes.snack(s);
        if (only.contains("refill")) GadgetScenes.refill(s);
        if (only.contains("pack")) PackScenes.pack(s);
        if (only.contains("sort")) SortScene.sort(s);
//? if !forge {
        if (only.contains("jei")) JeiScene.jei(s, Scenarios::openKey);
//?}
        if (only.contains("trinkets")) PackScenes.trinkets(s);
        if (only.contains("button")) ExtraScenes.button(s);
        if (only.contains("ui")) ExtraScenes.ui(s);
        if (only.contains("recipes")) ExtraScenes.recipes(s);
        if (only.contains("bedroll")) ExtraScenes.bedroll(s);
        if (only.contains("setdown")) ExtraScenes.setdown(s);
        if (only.contains("wash")) ExtraScenes.wash(s);
        if (only.contains("owner")) ExtraScenes.owner(s);
        if (only.contains("rejoin")) RejoinScene.rejoin(s);
        return s;
    }

    // ------------------------------------------------------------ two players on a dedicated server

    private static final BlockPos MP_SPOT = new BlockPos(0, -60, 1);

    private static boolean otherWears(Minecraft mc) {
        return mc.level.players().stream().anyMatch(p -> p != mc.player && !Bags.worn(p).isEmpty());
    }

//? if >=26.1 {
    private static boolean otherMoves(Minecraft mc, boolean up) {
        return mc.level.players().stream().filter(p -> p != mc.player)
            .map(p -> io.github.profetgit.profetsbackpack.client.moves.Moves.of(p.getId())).anyMatch(move -> move != null && move.up == up);
    }

//?}
    private static boolean diamonds(Minecraft mc) {
        return mc.gui.screen() != null && mc.player.containerMenu.getSlot(0).getItem().is(Items.DIAMOND)
            && mc.player.containerMenu.getSlot(0).getItem().getCount() == 5;
    }

    private static Script host(Script s) {
        s.until("the bag in hand", 2400, mc -> mc.player.getMainHandItem().is(Bags.item(Tier.LEATHER))).waitTicks(20);
        wearFromHand(s);
        openKey(s);
        s.until("the worn bag's screen", 100, Scenarios::diamonds)
            .check("open key: worn bag opens with its contents", mc -> null)
            .run(mc -> mc.player.closeContainer()).waitTicks(100);
        sneak(s, true);
        openKey(s);
        sneak(s, false);
        s.until("the bag set down", 100, mc -> mc.level.getBlockState(MP_SPOT).is(Bags.block(Tier.LEATHER)) && !worn(mc))
            .check("sneak + key: set down", mc -> null)
//? if >=26.1 {
            .until("the guest's hands on it", 2400, mc -> otherMoves(mc, true))
            .check("sees the guest swing it on", mc -> null)
//?}
            .until("the other player to take it", 2400, mc -> mc.level.getBlockState(MP_SPOT).isAir() && otherWears(mc))
            .check("sees the guest wear it", mc -> !worn(mc) ? null : "host still wears a bag")
            .waitTicks(60);
        return s;
    }

    private static Script guest(Script s) {
        s.until("the host to wear it", 2400, Scenarios::otherWears)
            .check("sees the host wear it", mc -> null).waitTicks(20)
            .check("the host's lantern lights the ground, without light blocks", mc -> {
                var host = mc.level.players().stream().filter(p -> p != mc.player).findFirst().orElse(null);
                if (host == null) return "no host";
                BlockPos at = host.blockPosition();
//? if >=26.1 {
                int light = io.github.profetgit.profetsbackpack.client.light.LanternLight.light(at, 0) >> 4;
                boolean block = mc.level.getBlockState(at.above()).is(net.minecraft.world.level.block.Blocks.LIGHT);
                return light >= 12 && !block ? null : "light " + light + ", light block " + block;
//?} else {
/*                int light = mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at);
                return light >= 12 ? null : "light " + light;
*///?}
            })
//? if >=26.1 {
            .until("the host's bag coming off", 2400, mc -> otherMoves(mc, false))
            .check("sees the host swing it down", mc -> null)
//?}
            .until("the bag on the ground", 2400, mc -> mc.level.getBlockState(MP_SPOT).is(Bags.block(Tier.LEATHER)))
            .waitTicks(20)
            .check("sees the host's back empty", mc -> otherWears(mc) ? "host still shown wearing it" : null);
        use(s, () -> MP_SPOT);
        s.until("the placed bag's screen", 100, Scenarios::diamonds)
            .check("opens another player's bag", mc -> null)
            .run(mc -> mc.player.closeContainer()).waitTicks(20);
        sneak(s, true);
        use(s, () -> MP_SPOT);
        sneak(s, false);
        s.until("the bag on my back", 100, Scenarios::worn).check("picks it up", mc -> null);
        openKey(s);
        s.until("contents still there", 100, Scenarios::diamonds).check("contents travelled", mc -> null).waitTicks(100);
        return s;
    }

    private static boolean recipeKnown;

    private static void smoke(Script s) {
        s.check("mod loaded", mc -> io.github.profetgit.profetsbackpack.platform.Platform.get().isModLoaded("profets_backpack") ? null : "profets_backpack not loaded")
            .capture("smoke", 1)
            .until("smoke frame written", 200, mc -> !SelfTest.capturing())
            .server(server -> {
                command(server, "give @p[advancements={profets_backpack:recipes/leather_backpack=true}] minecraft:stick 1");
                ServerPlayer p = sp(server);
                recipeKnown = false;
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(net.minecraft.world.item.Items.STICK)) recipeKnown = true;
                command(server, "clear @p minecraft:stick");
            })
            .check("the leather backpack recipe is in the book from the first minute", mc -> recipeKnown ? null : "recipe not unlocked")
            .waitTicks(10);
    }

    // ------------------------------------------------------------ helpers

    static ServerPlayer sp(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    /** A clean start: nothing carried or lying around, a bag with 5 diamonds in hand, 3 apples beside it. */
    private static void fresh(Script s) {
        s.server(server -> {
            ServerLevel level = server.overworld();
            ServerPlayer p = sp(server);
            p.closeContainer();
            Bags.put(p, ItemStack.EMPTY);
            p.getInventory().clearContent();
            level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(ItemEntity::discard);
            if (placed != null && level.getBlockEntity(placed) instanceof BagBlockEntity) {
                level.removeBlockEntity(placed);
                level.removeBlock(placed, false);
            }
            placed = null;
            command(server, "time set noon");
            command(server, "tp @p 0.5 " + ground + " 0.5 0 20");
            ItemStack bag = new ItemStack(Bags.item(Tier.LEATHER));
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5))));
            p.getInventory().setSelectedSlot(0);
            p.getInventory().setItem(0, bag);
            p.getInventory().setItem(8, new ItemStack(Items.APPLE, 3));
        }).run(mc -> mc.player.getInventory().setSelectedSlot(0)).waitTicks(20);
    }

    static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    /** Every bag and every marker item anywhere: inventory, back, ground, standing bag. */
    private static String count(MinecraftServer server) {
        ServerPlayer p = sp(server);
        ServerLevel level = p.level();
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) all.add(p.getInventory().getItem(i));
        all.add(Bags.worn(p));
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(e -> all.add(e.getItem()));
        if (placed != null && level.getBlockEntity(placed) instanceof BagBlockEntity bag) all.add(bag.bag());
        all.add(p.containerMenu.getCarried());
        int bags = 0, diamonds = 0, apples = 0;
        for (int i = 0; i < all.size(); i++) {
            ItemStack stack = all.get(i);
            List<ItemStack> with = new ArrayList<>();
            with.add(stack);
            if (stack.is(Bags.item(Tier.LEATHER))) {
                bags++;
                stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().forEach(with::add);
            }
            for (ItemStack item : with) {
                if (item.is(Items.DIAMOND)) diamonds += item.getCount();
                if (item.is(Items.APPLE)) apples += item.getCount();
            }
        }
        return "bags=" + bags + " diamonds=" + diamonds + " apples=" + apples;
    }

    private static void same(Script s, String name) {
        s.waitTicks(5).server(server -> counted = count(server))
            .check(name + ": nothing lost or copied", mc -> counted.equals(ALL) ? null : counted);
    }

    private static boolean worn(Minecraft mc) {
        return !Bags.worn(mc.player).isEmpty();
    }

    private static void sneak(Script s, boolean on) {
        s.run(mc -> mc.options.keyShift.setDown(on)).waitTicks(8);
    }

    static void openKey(Script s) {
        s.run(mc -> KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B))).waitTicks(10);
    }

    private static void wearFromHand(Script s) {
        s.run(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND))
            .until("the bag to be on the back", 100, Scenarios::worn);
    }

    private static void use(Script s, java.util.function.Supplier<BlockPos> pos) {
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos.get()), Direction.UP, pos.get(), false))).waitTicks(10);
    }

    private static void watch(Minecraft mc) {
        Swing swing = Swing.of(mc.player);
        peak[0] = Math.max(peak[0], swing.pitch);
        peak[1] = Math.max(peak[1], Math.abs(swing.roll));
        peak[2] = Math.max(peak[2], Math.abs(swing.drop));
    }

    // ------------------------------------------------------------ scenes

    private static void wear(Script s) {
        fresh(s);
        wearFromHand(s);
        same(s, "wear");
        s.run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture("wear-still", 1).waitTicks(5)
            .run(mc -> {
                peak[0] = peak[1] = peak[2] = 0;
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
            })
            .capture("wear-run", 150)
            .each(20, Scenarios::watch)
            .run(mc -> mc.options.keyJump.setDown(true))
            .each(4, Scenarios::watch)
            .run(mc -> mc.options.keyJump.setDown(false))
            .each(20, Scenarios::watch)
            // spin while running
            .each(20, mc -> {
                mc.player.setYRot(mc.player.getYRot() + 9);
                watch(mc);
            })
            .run(mc -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
            })
            .each(25, Scenarios::watch)
            .until("run frames written", 600, mc -> !SelfTest.capturing())
            .server(server -> command(server, "tp @p 0.5 " + (ground + 3) + " 0.5 -40 10"))
            .capture("wear-land", 100).each(50, Scenarios::watch)
            .until("landing frames written", 600, mc -> !SelfTest.capturing())
            // three-quarter view: running diagonally turns the body away from the camera; jump, stop dead
            .server(server -> command(server, "tp @p 0.5 " + ground + " 0.5 0 12")).waitTicks(30)
            .run(mc -> {
                mc.gui.hud.toggle();
                mc.options.keyUp.setDown(true);
                mc.options.keyLeft.setDown(true);
                mc.options.keySprint.setDown(true);
            })
            .capture("wear-side", 200)
            .waitTicks(25)
            .run(mc -> mc.options.keyJump.setDown(true)).waitTicks(4)
            .run(mc -> mc.options.keyJump.setDown(false)).waitTicks(22)
            .run(mc -> {
                mc.options.keyUp.setDown(false);
                mc.options.keyLeft.setDown(false);
                mc.options.keySprint.setDown(false);
            })
            .until("side frames written", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.gui.hud.toggle())
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(20)
            .capture("wear-front", 1).waitTicks(5)
            .run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void place(Script s) {
        fresh(s);
        wearFromHand(s);
        s.run(mc -> mc.player.setXRot(40)).waitTicks(5);
        sneak(s, true);
        s.capture("place-down", 60);
        openKey(s);
        sneak(s, false);
        s.waitTicks(20).run(mc -> placed = new BlockPos(0, ground, 1))
            .check("set down in front", mc -> mc.level.getBlockState(placed).is(Bags.block(Tier.LEATHER)) && !worn(mc) ? null
                : "block " + mc.level.getBlockState(placed) + " worn " + worn(mc));
        same(s, "set down");
        s.server(server -> sp(server).getInventory().setSelectedSlot(3)).run(mc -> mc.player.getInventory().setSelectedSlot(3))
            .until("placed frames", 600, mc -> !SelfTest.capturing())
            .capture("place-open", 60);
        use(s, () -> placed);
        s.until("the screen", 100, mc -> mc.gui.screen() != null)
            .check("flap open", mc -> mc.level.getBlockState(placed).getValue(BagBlock.OPEN) ? null : "not open")
            .waitTicks(5).capture("place-screen", 1).waitTicks(5)
            // shift-click the apples in and back out (hotbar slot 9 of 9 is menu slot 44)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 44, 0, ContainerInput.QUICK_MOVE, mc.player))
            .waitTicks(10)
            .check("apples go in", mc -> mc.player.containerMenu.getSlot(1).getItem().is(Items.APPLE) ? null
                : "slot 1 " + mc.player.containerMenu.getSlot(1).getItem());
        same(s, "apples in bag");
        s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 1, 0, ContainerInput.QUICK_MOVE, mc.player))
            .waitTicks(10);
        // a second bag is refused
        s.server(server -> sp(server).getInventory().setItem(7, new ItemStack(Bags.item(Tier.LEATHER)))).waitTicks(10)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 43, 0, ContainerInput.QUICK_MOVE, mc.player))
            .waitTicks(10)
            .check("no bag inside a bag", mc -> {
                for (int i = 0; i < 9; i++) if (mc.player.containerMenu.getSlot(i).getItem().is(Bags.item(Tier.LEATHER))) return "bag in slot " + i;
                return null;
            })
            .server(server -> sp(server).getInventory().setItem(7, ItemStack.EMPTY))
            .capture("place-close", 60)
            .run(mc -> mc.player.closeContainer()).waitTicks(30)
            .check("flap closed", mc -> !mc.level.getBlockState(placed).getValue(BagBlock.OPEN) ? null : "still open")
            .until("close frames", 600, mc -> !SelfTest.capturing());
        // the flap on its own, as someone standing by sees it
        s.server(server -> command(server, "tp @p -1.3 " + ground + " 2.9 -130 35")).waitTicks(20)
            .capture("flap", 130)
            .waitTicks(5)
            .server(server -> flap(server, true)).waitTicks(30)
            .server(server -> flap(server, false)).waitTicks(20)
            .until("flap frames", 600, mc -> !SelfTest.capturing())
            .server(server -> command(server, "tp @p 0.5 " + ground + " 0.5 0 40")).waitTicks(10);
        sneak(s, true);
        use(s, () -> placed);
        sneak(s, false);
        s.check("picked up", mc -> worn(mc) && mc.level.getBlockState(placed).isAir() ? null : "worn " + worn(mc));
        same(s, "pick up");
        // broken by hand, then caught in an explosion
        sneak(s, true);
        openKey(s);
        sneak(s, false);
        // stand back, so the dropped bag stays on the ground for the explosion
        s.server(server -> command(server, "tp @p 0.5 " + ground + " -7.5"))
            .server(server -> server.overworld().destroyBlock(placed, true)).waitTicks(5);
        same(s, "broken");
        s.server(server -> command(server, "summon tnt 0.5 " + ground + " 1.5 {fuse:1}")).waitTicks(30);
        same(s, "after TNT");
    }

    private static void flap(MinecraftServer server, boolean open) {
        ServerLevel level = server.overworld();
        level.setBlockAndUpdate(placed, level.getBlockState(placed).setValue(BagBlock.OPEN, open));
    }

    private static final String[] COLOURS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};

    /** Sixteen dyes and the plain bag in a row for each tier, seen from the front; some with a lantern. */
    private static void tiers(Script s) {
        String[] tiers = {"leather", "iron", "netherite"};
        s.server(server -> {
            ServerPlayer p = sp(server);
            command(server, "time set noon");
            command(server, "gamemode spectator @p");
            for (int t = 0; t < 3; t++) {
                for (int c = -1; c < 16; c++) {
                    String comp = c < 0 ? "" : "\"profets_backpack:color\":\"" + COLOURS[c] + "\"";
                    if (c % 4 == 1) comp += (comp.isEmpty() ? "" : ",") + "\"profets_backpack:lantern\":[{slot:0,item:{id:\"minecraft:lantern\",count:1}}]";
                    String id = "profets_backpack:" + tiers[t] + "_backpack";
                    command(server, "setblock " + (c - 8) + " " + ground + " " + (-6 - t * 4) + " " + id
                        + "[facing=south]{bag:{id:\"" + id + "\",count:1,components:{" + comp + "}}}");
                }
            }
        }).run(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.gui.hud.toggle();
        });
        for (int t = 0; t < 3; t++) {
            int tier = t;
            s.server(server -> command(server, "tp @p -0.5 " + (ground + 1) + " " + (-6 - tier * 4 + 6) + " 180 28")).waitTicks(40)
                .capture("tiers-" + tiers[t], 1).waitTicks(8);
        }
        s.run(mc -> mc.gui.hud.toggle()).server(server -> command(server, "gamemode survival @p"));
    }

    /** A netherite bag with a lantern: the menu slot, the light, and the swing in clips from behind and the side. */
    private static void lantern(Script s) {
        s.server(server -> {
            ServerPlayer p = sp(server);
            p.closeContainer();
            p.getInventory().clearContent();
            command(server, "time set midnight");
            command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            ItemStack bag = new ItemStack(net.minecraft.world.item.Items.AIR);
            bag = new ItemStack(Bags.item(io.github.profetgit.profetsbackpack.bag.Tier.NETHERITE));
            Bags.COLOR.set(bag, net.minecraft.world.item.DyeColor.BLUE);
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(p, bag);
        }).waitTicks(30)
            .check("light from the lantern", mc -> Bags.light(Bags.worn(mc.player)) == 15 ? null : "light " + Bags.light(Bags.worn(mc.player)))
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture("lantern-still", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true))
            .capture("lantern-walk", 90)
            .waitTicks(60)
            .run(mc -> mc.options.keyUp.setDown(false)).waitTicks(50)
            .until("walk frames written", 600, mc -> !SelfTest.capturing())
            .run(mc -> {
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
            })
            .waitTicks(20)
            .run(mc -> mc.options.keyUp.setDown(false)).waitTicks(2)
            .run(mc -> mc.options.keySprint.setDown(false))
            .capture("lantern-stop", 120).waitTicks(80)
            .until("stop frames written", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(20)
            .capture("lantern-front", 1).waitTicks(5)
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK))
            .run(mc -> KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B))).waitTicks(20)
            .check("bag screen has the lantern slot", mc -> {
                var menu = mc.player.containerMenu;
                int lantern = 54 + 36;
                return menu instanceof io.github.profetgit.profetsbackpack.bag.BagMenu && menu.getSlot(lantern).getItem().is(Items.LANTERN)
                    && menu.slots.size() == 54 + 36 + 1 + io.github.profetgit.profetsbackpack.bag.Tier.NETHERITE.gadgetSlots + 1 + 10 ? null : "menu " + menu.getClass().getSimpleName() + " slots " + menu.slots.size();
            })
            .capture("lantern-screen", 1).waitTicks(5)
            .server(server -> sp(server).getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE))).waitTicks(5)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 54 + 27, 0,
                net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player)).waitTicks(10)
            .check("shift-click straps a tool to the bag", mc -> Bags.tool(Bags.worn(mc.player)).is(Items.IRON_PICKAXE)
                && mc.player.getInventory().getItem(0).isEmpty() ? null : "strap " + Bags.tool(Bags.worn(mc.player)))
            .capture("strap-screen", 1).waitTicks(5)
            .run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,
                ((io.github.profetgit.profetsbackpack.bag.BagMenu) mc.player.containerMenu).toolIndex(), 0,
                net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player)).waitTicks(10)
            .server(server -> counted = String.valueOf(sp(server).getInventory().countItem(Items.IRON_PICKAXE)))
            .check("shift-click takes the tool back, one of it", mc -> Bags.tool(Bags.worn(mc.player)).isEmpty() && counted.equals("1")
                ? null : "strap " + Bags.tool(Bags.worn(mc.player)) + " in inventory " + counted)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
    }

    /** A bag over a chestplate, walked and jumped, filmed close from behind. */
    private static void armour(Script s) {
        s.server(server -> {
            ServerPlayer p = sp(server);
            command(server, "time set noon");
            command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            ItemStack bag = new ItemStack(Bags.item(io.github.profetgit.profetsbackpack.bag.Tier.IRON));
            Bags.put(p, bag);
        }).waitTicks(30)
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)).waitTicks(20)
            .capture("armour-still", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true))
            .capture("armour-walk", 90).waitTicks(40)
            .run(mc -> mc.options.keyJump.setDown(true)).waitTicks(4)
            .run(mc -> mc.options.keyJump.setDown(false)).waitTicks(40)
            .run(mc -> mc.options.keyUp.setDown(false))
            .until("armour frames written", 600, mc -> !SelfTest.capturing());
    }

    /** A hopper above a set-down bag fills it. */
    private static void hopper(Script s) {
        s.server(server -> {
            ServerPlayer p = sp(server);
            command(server, "time set noon");
            command(server, "tp @p 0.5 " + ground + " 0.5 0 12");
            command(server, "setblock 0 " + ground + " 4 profets_backpack:iron_backpack[facing=north]{bag:{id:\"profets_backpack:iron_backpack\",count:1}}");
            command(server, "setblock 0 " + (ground + 1) + " 4 minecraft:hopper[facing=down]{Items:[{Slot:0,id:\"minecraft:cobblestone\",count:3}]}");
        }).waitTicks(60)
            .check("hopper filled the bag", mc -> {
                var server = mc.getSingleplayerServer();
                int[] n = {0};
                try {
                    server.submit(() -> {
                        if (server.overworld().getBlockEntity(new BlockPos(0, ground, 4)) instanceof BagBlockEntity bag) {
                            for (int i = 0; i < bag.getContainerSize(); i++) n[0] += bag.getItem(i).getCount();
                        }
                    }).join();
                } catch (RuntimeException e) {
                    return e.toString();
                }
                return n[0] == 3 ? null : "cobblestone in the bag: " + n[0];
            });
    }

    private static void death(Script s) {
        fresh(s);
        wearFromHand(s);
        kill(s);
        s.check("back empty after death", mc -> !worn(mc) ? null : "still worn");
        // the loose apples drop too, as vanilla does; keepInventory and the void keep the bag on
        same(s, "death");
        fresh(s);
        wearFromHand(s);
        s.server(server -> server.overworld().getGameRules().set(GameRules.KEEP_INVENTORY, true, server));
        kill(s);
        s.check("keepInventory: still worn", mc -> worn(mc) ? null : "not worn");
        same(s, "keepInventory death");
        s.server(server -> {
            server.overworld().getGameRules().set(GameRules.KEEP_INVENTORY, false, server);
            command(server, "tp @p 0.5 -200 0.5");
        }).until("void death", 400, mc -> !mc.player.isAlive());
        respawn(s);
        s.check("void: still worn", mc -> worn(mc) ? null : "not worn")
            .server(server -> counted = count(server))
            .check("void: bag and contents kept", mc -> counted.startsWith("bags=1 diamonds=5") ? null : counted);
    }

    static void kill(Script s) {
        s.server(server -> command(server, "kill @p")).until("death", 200, mc -> !mc.player.isAlive());
        respawn(s);
    }

    private static void respawn(Script s) {
        s.waitTicks(30).run(mc -> mc.player.respawn())
            .until("respawn", 400, mc -> mc.player.isAlive() && mc.gui.screen() == null)
            .server(server -> command(server, "tp @p 0.5 " + ground + " 0.5 0 20")).waitTicks(2);
    }
}
