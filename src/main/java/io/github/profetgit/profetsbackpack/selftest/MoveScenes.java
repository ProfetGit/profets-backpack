package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagKeyPayload;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Carry;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.SwapToolPayload;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.CarriedDraw;
import io.github.profetgit.profetsbackpack.client.moves.FirstPerson;
import io.github.profetgit.profetsbackpack.client.moves.Moves;
import io.github.profetgit.profetsbackpack.client.moves.Shown;
import io.github.profetgit.profetsbackpack.platform.Platform;
import io.github.profetgit.profetsbackpack.platform.compat.FirstPersonBody;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The set-down and take-up moves: {@code moves} checks them, {@code moves-look} holds them still at chosen moments (first
 * person and from around), {@code moves-film} records them running. {@code -Dprofets_backpack.selftest.views} picks
 * which of fp, far, front, back (the film also ahead and down: own eyes, looking level or at your feet); {@code .tier}, {@code .left}.
 */
final class MoveScenes {
    private MoveScenes() {}

    private static String result = "";
    private static boolean probing;
    private static int frames, twice, none, both;
    private static float jump, sizeOff, held, stretch;
    private static final Vector3f before = new Vector3f();
    private static boolean had;
    private static double lastAt;
    private static int wornSeen, blockSeen, carriedSeen;
    private static boolean third;
    private static int armsSeen;
    private static int lastPhase;

    /** The game's own clock at each filmed frame, so the film can be cut to real speed. */
    static final StringBuilder stamps = new StringBuilder();
    /** Something a film wants done between two frames, like turning the head. */
    static java.util.function.Consumer<Minecraft> eachFrame;

    static void onFrame() {
        int worn = CarriedDraw.wornDraws - wornSeen, block = CarriedDraw.blockDraws - blockSeen, carried = CarriedDraw.carriedDraws - carriedSeen;
        wornSeen = CarriedDraw.wornDraws;
        blockSeen = CarriedDraw.blockDraws;
        carriedSeen = CarriedDraw.carriedDraws;
        if (SelfTest.capturing()) stamps.append(Moves.now()).append('\n');
        if (eachFrame != null) eachFrame.accept(Minecraft.getInstance());
        if (!probing) return;
        frames++;
        if (carried > 1) twice++;
        if (third) {
            if (worn + block + carried == 0) none++;
            else if (worn + block + carried > 1) both++;
        } else if (carried > 0 && block > 0) both++;
        Vector3f at = third ? Shown.lastCarried : FirstPerson.lastCarried;
        if (carried > 0) {
            // blocks per tick: a throw is fast, a jump is faster still
            if (had) jump = Math.max(jump, at.distance(before) / (float) Math.max(Moves.now() - lastAt, 0.34));
            lastAt = Moves.now();
            before.set(at);
        }
        had = carried > 0;
        if (!third && carried > 0) sizeOff = Math.max(sizeOff, Math.abs(FirstPerson.size / (0.5F * Tier.SIZE) - 1));
        if (!third && Moves.of(Minecraft.getInstance().player.getId()) != null) {
            held = Math.max(held, FirstPerson.held);
            stretch = Math.max(stretch, FirstPerson.stretch);
        }
    }

    private static String prop(String name, String fallback) {
        return System.getProperty("profets_backpack.selftest." + name, fallback);
    }

    private static Tier tier() {
        return Tier.valueOf(prop("tier", "LEATHER").toUpperCase(java.util.Locale.ROOT));
    }

    private static void stage(Script s) {
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.closeContainer();
            Bags.put(p, ItemStack.EMPTY);
            p.getInventory().clearContent();
            int g = Scenarios.ground;
            Scenarios.command(server, "fill -8 " + (g - 1) + " -8 8 " + (g - 1) + " 8 minecraft:grass_block");
            // bags other scenes left standing would be counted as a second one
            Scenarios.command(server, "fill -32 " + g + " -32 32 " + (g + 5) + " 32 minecraft:air");
            Scenarios.command(server, "kill @e[type=armor_stand]");
            Scenarios.command(server, "gamerule spawn_mobs false");
            Scenarios.command(server, "time set noon");
            level(server).getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(ItemEntity::discard);
            Scenarios.command(server, "tp @p 0.5 " + g + " 0.5 0 45");
            p.setMainArm(prop("left", "").isEmpty() ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
            ItemStack bag = new ItemStack(Bags.item(tier()));
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5))));
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
            Bags.put(p, bag);
            if (!prop("held", "").isEmpty()) p.getInventory().setItem(p.getInventory().getSelectedSlot(), new ItemStack(Items.IRON_SWORD));
        }).run(mc -> mc.options.fov().set(Integer.parseInt(prop("fov", "70")))).run(mc -> mc.options.mainHand().set(prop("left", "").isEmpty() ? HumanoidArm.RIGHT : HumanoidArm.LEFT)).waitTicks(40);
    }

    /** Punchy keeps its animations in a pack that a new game folder has switched off. */
    private static void punchy(Script s) {
        s.run(mc -> {
            var packs = mc.getResourcePackRepository();
            packs.reload();
            boolean added = false;
            for (String id : packs.getAvailableIds()) {
                if (id.contains("punchy") && !packs.getSelectedIds().contains(id)) added |= packs.addPack(id);
            }
            if (added) mc.reloadResourcePacks();
            SelfTest.record("moves: packs", true, String.join(", ", packs.getSelectedIds()));
        }).waitTicks(5).until("packs loaded", 1200, mc -> mc.gui.overlay() == null).waitTicks(20).run(mc -> mc.gui.setScreen(null));
    }

    private static net.minecraft.server.level.ServerLevel level(MinecraftServer server) {
        return server.overworld();
    }

    /** 1 block ahead, or 4 for far. */
    private static BlockPos spot(boolean far) {
        return new BlockPos(0, Scenarios.ground, far ? 3 : 1);
    }

    private static void setDown(Script s, boolean far) {
        if (!far) {
            s.run(mc -> Platform.get().toServer(new BagKeyPayload(true)));
            return;
        }
        s.run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(
                new Vec3(0.5, Scenarios.ground, 3.5), Direction.UP, spot(true).below(), false)))
            .waitTicks(1)
            .run(mc -> mc.options.keyShift.setDown(false));
    }

    /** A sneaking click on the bag; {@code stay}: sneak is held through the move. */
    private static void takeUp(Script s, boolean far) {
        s.run(mc -> mc.options.keyShift.setDown(true)).waitTicks(8)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(spot(far)).add(0, -0.1, 0), Direction.UP, spot(far), false)))
            .waitTicks(1)
            .run(mc -> mc.options.keyShift.setDown(false));
    }

    private static String tally(MinecraftServer server, boolean far) {
        ServerPlayer p = Scenarios.sp(server);
        int bags = 0, diamonds = 0;
        java.util.ArrayList<ItemStack> all = new java.util.ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) all.add(p.getInventory().getItem(i));
        all.add(Bags.worn(p));
        all.add(p.containerMenu.getCarried());
        level(server).getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64)).forEach(e -> all.add(e.getItem()));
        if (level(server).getBlockEntity(spot(far)) instanceof BagBlockEntity bag) all.add(bag.bag());
        for (ItemStack stack : all) {
            if (!Bags.isBag(stack)) continue;
            bags++;
            diamonds += stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                .mapToInt(ItemStack::getCount).sum();
        }
        return "bags=" + bags + " diamonds=" + diamonds + (Bags.worn(p).isEmpty() ? " off" : " worn");
    }

    private static void count(Script s, String name, boolean far, String want) {
        s.server(server -> result = tally(server, far))
            .check("moves: " + name + ", nothing lost or copied", mc -> result.equals(want) ? null : result);
    }

    private static void probe(Script s, boolean outside) {
        s.run(mc -> {
            probing = true;
            third = outside || FirstPersonBody.shown();
            armsSeen = FirstPerson.armDraws;
            frames = twice = none = both = 0;
            jump = 0;
            had = false;
            Shown.handError = Shown.sizeError = sizeOff = held = stretch = 0;
        });
    }

    private static void judge(Script s, String name) {
        s.check("moves: " + name + ", one bag on screen", mc -> twice == 0 && none == 0 && both == 0 ? null
                : "of " + frames + " frames: carried twice " + twice + ", no bag " + none + ", two bags " + both)
            .check("moves: " + name + ", no jump", mc -> jump < 1.5F && frames > 20 ? null : "fastest " + jump + " blocks a tick over " + frames + " frames");
        if (name.endsWith("first person") && FirstPersonBody.shown()) {
            s.check("moves: " + name + ", no second pair of arms over the body", mc -> FirstPerson.armDraws == armsSeen ? null
                : "our own arms drawn " + (FirstPerson.armDraws - armsSeen) + " times");
        }
        if (name.endsWith("outside")) {
            s.check("moves: " + name + ", hands on their grips", mc -> Shown.handError < 1.5F ? null : "off by " + Shown.handError + " model pixels at " + Shown.handErrorAt + " s");
        }
        s.check("moves: " + name + ", the bag keeps its size", mc -> Math.max(sizeOff, Shown.sizeError) < 0.01F ? null
            : "off by " + Math.max(sizeOff, Shown.sizeError) * 100 + " %");
        if (name.endsWith("first person") && !FirstPersonBody.shown()) {
            boolean near = name.contains("near");
            s.check("moves: " + name + ", arms no longer than arms", mc -> stretch <= 1.0801F && (!near || held < 0.12F) ? null
                : "stretched " + stretch + ", held back " + held + " blocks");
        }
        s.run(mc -> {
            SelfTest.record("moves: " + name + " numbers", true, "frames " + frames + ", biggest step " + jump + ", hand error " + Shown.handError + " at " + Shown.handErrorAt
                + ", size off " + Math.max(sizeOff, Shown.sizeError) + ", arm stretch " + stretch + ", held back " + held);
            probing = false;
        });
    }

    static void moves(Script s) {
        for (boolean outside : new boolean[] {false, true}) {
            for (boolean far : new boolean[] {false, true}) {
                String name = (far ? "far " : "near ") + (outside ? "outside" : "first person");
                stage(s);
                // from behind: in front, the camera ends up against the bag and looks away from it, and Forge skips what is out of view
                s.run(mc -> mc.options.setCameraType(outside ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON)).waitTicks(5);
                if (far) s.run(mc -> mc.player.setXRot(28)).waitTicks(3);
                probe(s, outside);
                setDown(s, far);
                s.waitTicks(25);
                judge(s, "set down " + name);
                count(s, "set down " + name, far, "bags=1 diamonds=5 off");
                probe(s, outside);
                takeUp(s, far);
                s.waitTicks(26);
                judge(s, "take up " + name);
                count(s, "take up " + name, far, "bags=1 diamonds=5 worn");
            }
        }
        // the game never waits
        stage(s);
        s.run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON)).waitTicks(5);
        setDown(s, false);
        s.waitTicks(3)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(spot(false)), Direction.UP, spot(false), false)))
            .waitTicks(6)
            .check("moves: the bag opens when clicked in mid move", mc -> mc.player.containerMenu instanceof BagMenu ? null : "no bag screen")
            .run(mc -> mc.player.closeContainer()).waitTicks(20);
        stage(s);
        setDown(s, false);
        s.waitTicks(4).server(server -> level(server).destroyBlock(spot(false), true)).waitTicks(8)
            .check("moves: breaking the bag ends the move", mc -> Moves.of(mc.player.getId()) == null ? null : "still moving");
        count(s, "broken in mid move", false, "bags=1 diamonds=5 off");
        s.run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static final float[] DOWN = {0, 0.04F, 0.08F, 0.12F, 0.16F, 0.20F, 0.24F, 0.28F, 0.32F, 0.36F, 0.40F, 0.45F, 0.50F, 0.555F, 0.59F, 0.63F, 0.68F, 0.73F, 0.78F};
    private static final float[] UP = {0, 0.04F, 0.08F, 0.12F, 0.17F, 0.22F, 0.27F, 0.31F, 0.35F, 0.39F, 0.43F, 0.47F, 0.51F, 0.55F, 0.59F, 0.64F, 0.70F, 0.76F, 0.82F};

    private static void view(Script s, String view) {
        s.run(mc -> {
            boolean own = view.equals("fp") || view.equals("far") || view.equals("ahead") || view.equals("down");
            mc.options.setCameraType(own ? CameraType.FIRST_PERSON : view.equals("front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        });
    }

    /** From outside, the head is turned after the click so the camera stands to one side. */
    private static void turn(Script s, String view) {
        if (view.equals("fp")) return;
        float yaw = view.equals("far") ? 0 : view.equals("front") ? 46 : -48;
        float pitch = view.equals("far") ? 26 : view.equals("front") ? 12 : 22;
        s.run(mc -> {
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
            mc.player.yHeadRot = mc.player.yHeadRotO = yaw;
        });
    }

    static void look(Script s) {
        punchy(s);
        for (String view : prop("views", "fp+far+front+back").split("\\+")) {
            boolean far = view.equals("far");
            stage(s);
            view(s, view);
            if (far) s.run(mc -> mc.player.setXRot(28));
            s.run(mc -> {
                if (!mc.gui.hud.isHidden() && !view.equals("fp") && !far) mc.gui.hud.toggle();
                Moves.frozen = 0;
            }).waitTicks(5)
                .capture(view + "-rest", 1).until("still written", 200, mc -> !SelfTest.capturing());
            setDown(s, far);
            s.waitTicks(3);
            turn(s, view);
            s.waitTicks(12);
            stills(s, view + "-down", DOWN);
            s.run(mc -> Moves.frozen = 2).waitTicks(5);
            s.run(mc -> Moves.frozen = -1).waitTicks(30).run(mc -> {
                Moves.frozen = 0;
                mc.player.setYRot(0);
                mc.player.setXRot(far ? 28 : 45);
                mc.player.yHeadRot = mc.player.yHeadRotO = 0;
            }).waitTicks(20);
            takeUp(s, far);
            s.waitTicks(3);
            turn(s, view);
            s.waitTicks(12);
            stills(s, view + "-up", UP);
            s.run(mc -> {
                Moves.frozen = -1;
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            }).waitTicks(30);
        }
    }

    private static void stills(Script s, String name, float[] times) {
        for (int i = 0; i < times.length; i++) {
            float t = times[i];
            s.run(mc -> Moves.frozen = t).waitTicks(2)
                .capture(String.format("%s-%02d", name, i), 1)
                .until("still written", 200, mc -> !SelfTest.capturing());
        }
    }

    /** The bag in the hand, the tool swap and opening it, filmed through the player's own eyes, with Punchy when it is there. */
    static void held(Script s) {
        punchy(s);
        stage(s);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            p.getInventory().setSelectedSlot(0);
            p.getInventory().setItem(0, Bags.worn(p).copy());
            Bags.put(p, ItemStack.EMPTY);
        }).run(mc -> {
            mc.player.getInventory().setSelectedSlot(0);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setXRot(10);
        }).waitTicks(60).run(mc -> mc.gui.setScreen(null)).waitTicks(20);
        if (prop("views", "").equals("sprint")) {
            sprintOfHeld(s);
            return;
        }
        if (prop("views", "").equals("swing")) {
            swingOfHeld(s);
            return;
        }
        if (prop("views", "").equals("still")) {
            stillsOfHeld(s);
            return;
        }
        filmed(s, "held-bag");
        s.waitTicks(30)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(30)
            .run(mc -> mc.options.keySprint.setDown(true)).waitTicks(30)
            .run(mc -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
            }).waitTicks(20)
            .run(mc -> mc.options.keyJump.setDown(true)).waitTicks(2)
            .run(mc -> mc.options.keyJump.setDown(false)).waitTicks(20)
            .run(mc -> KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(0))).waitTicks(20)
            .run(mc -> mc.player.getInventory().setSelectedSlot(1)).waitTicks(25)
            .run(mc -> mc.player.getInventory().setSelectedSlot(0)).waitTicks(35)
            .run(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND)).waitTicks(30)
            .check("used from the hand: on the back", mc -> !Bags.worn(mc.player).isEmpty() ? null : "not worn");
        cut(s);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            ItemStack bag = Bags.worn(p).copy();
            Bags.put(p, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, bag);
        }).waitTicks(30);
        filmed(s, "held-off");
        s.waitTicks(20)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(30)
            .run(mc -> mc.options.keyUp.setDown(false)).waitTicks(20);
        cut(s);
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            Bags.put(p, p.getOffhandItem().copy());
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        }).waitTicks(30);
        filmed(s, "held-swap");
        s.waitTicks(20)
            .run(mc -> Platform.get().toServer(new SwapToolPayload())).waitTicks(30)
            .check("swap: the pickaxe is in the hand", mc -> mc.player.getMainHandItem().is(Items.IRON_PICKAXE) ? null : "holding " + mc.player.getMainHandItem())
            .run(mc -> Platform.get().toServer(new SwapToolPayload())).waitTicks(30)
            .check("swap: and back on the bag", mc -> mc.player.getMainHandItem().isEmpty() ? null : "holding " + mc.player.getMainHandItem());
        cut(s);
        filmed(s, "held-open");
        s.waitTicks(10)
            .run(mc -> Platform.get().toServer(new BagKeyPayload(false))).waitTicks(20)
            .check("the worn bag opens", mc -> mc.player.containerMenu instanceof BagMenu ? null : "no bag screen")
            .run(mc -> mc.player.closeContainer()).waitTicks(20)
            .run(mc -> Platform.get().toServer(new BagKeyPayload(true))).waitTicks(35)
            .run(mc -> {
                BlockPos at = BlockPos.betweenClosedStream(mc.player.blockPosition().offset(-4, -2, -4), mc.player.blockPosition().offset(4, 2, 4))
                    .filter(p -> mc.level.getBlockState(p).is(Bags.block(tier()))).map(BlockPos::immutable).findFirst().orElse(mc.player.blockPosition());
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            }).waitTicks(20)
            .check("the set-down bag opens", mc -> mc.player.containerMenu instanceof BagMenu ? null : "no bag screen")
            .run(mc -> mc.player.closeContainer()).waitTicks(30);
        cut(s);
    }

    /** A sprint with the bag in the main hand, then in the off hand, to see that it stays in the fist. */
    private static void sprintOfHeld(Script s) {
        sprint(s, "bag");
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            ItemStack bag = p.getInventory().getItem(0);
            p.getInventory().setItem(0, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, bag);
        });
        sprint(s, "off");
    }

    private static void sprint(Script s, String name) {
        s.waitTicks(30).capture("sprint-" + name + "-still", 1).until("still written", 200, mc -> !SelfTest.capturing())
            .run(mc -> {
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
            }).waitTicks(15).capture("sprint-" + name, 90).until("frames", 600, mc -> !SelfTest.capturing())
            .check("still sprinting: " + name, mc -> mc.player.isSprinting() ? null : "not sprinting")
            .run(mc -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
            });
    }

    /** How far the held lantern moves while the player only turns, then only looks up and down, then only walks. */
    private static void swingOfHeld(Script s) {
        String[] parts = {"turn", "look", "walk"};
        for (String part : parts) {
            float[] low = {9, 9, 9, 9}, high = {-9, -9, -9, -9};
            int[] tick = {0};
            s.run(mc -> {
                mc.player.setYRot(0);
                mc.player.setXRot(10);
            }).waitTicks(60).run(mc -> mc.options.keyUp.setDown(part.equals("walk")));
            s.capture("swing-" + part, 120).each(100, mc -> {
                int t = tick[0]++;
                if (part.equals("turn")) mc.player.setYRot(mc.player.getYRot() + (t / 20 % 2 == 0 ? 9 : -9));
                if (part.equals("look")) mc.player.setXRot(10 + 35 * (float) Math.sin(t * 0.25));
                float[] a = io.github.profetgit.profetsbackpack.client.HeldSwing.probe(mc.player);
                if (a == null) return;
                for (int i = 0; i < 4; i++) {
                    low[i] = Math.min(low[i], a[i]);
                    high[i] = Math.max(high[i], a[i]);
                }
            }).until("frames", 600, mc -> !SelfTest.capturing())
                .run(mc -> mc.options.keyUp.setDown(false))
                .check("held lantern on " + part, mc -> {
                    String text = String.format(java.util.Locale.ROOT, "chain %.2f/%.2f lamp %.2f/%.2f rad", high[0] - low[0], high[1] - low[1], high[2] - low[2], high[3] - low[3]);
                    SelfTest.record("held swing " + part, true, text);
                    return Math.max(high[2] - low[2], high[3] - low[3]) > 0.15F ? null : text;
                });
        }
    }

    private static void stillsOfHeld(Script s) {
        for (Tier tier : Tier.values()) still(s, tier.name().toLowerCase(java.util.Locale.ROOT), tier, true);
        still(s, "bare", Tier.values()[0], false);
    }

    private static void still(Script s, String name, Tier tier, boolean dressed) {
        s.server(server -> {
            ServerPlayer p = Scenarios.sp(server);
            ItemStack bag = new ItemStack(Bags.item(tier));
            if (dressed) {
                Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
                Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
            }
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.getInventory().setItem(0, bag);
        }).waitTicks(30).capture("still-" + name, 1).until("still written", 200, mc -> !SelfTest.capturing())
            .server(server -> {
                ServerPlayer p = Scenarios.sp(server);
                ItemStack bag = p.getInventory().getItem(0);
                p.getInventory().setItem(0, ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND, bag);
            }).waitTicks(30).capture("still-" + name + "-off", 1).until("still written", 200, mc -> !SelfTest.capturing());
    }

    private static void filmed(Script s, String name) {
        s.run(mc -> stamps.setLength(0)).capture(name, 6000);
    }

    private static void cut(Script s) {
        s.run(mc -> SelfTest.stopCapture(stamps.toString())).until("frames written", 2400, mc -> SelfTest.written()).waitTicks(5);
    }

    /** The game runs at a quarter of its speed while it is filmed, so no frame of the move is missed. */
    static void film(Script s) {
        punchy(s);
        for (String view : prop("views", "fp+far+front").split("\\+")) {
            boolean far = view.equals("far"), front = view.equals("front");
            stage(s);
            view(s, view);
            if (far) s.run(mc -> mc.player.setXRot(28));
            if (view.equals("ahead")) s.run(mc -> mc.player.setXRot(0));
            if (view.equals("down")) s.run(mc -> mc.player.setXRot(70));
            s.run(mc -> {
                if (!mc.gui.hud.isHidden() && front) mc.gui.hud.toggle();
            });
            if (front) turn(s, view);
            // other mods' first-run guides would cover the view and pause the game
            s.waitTicks(20).run(mc -> mc.gui.setScreen(null)).waitTicks(40).run(mc -> mc.gui.setScreen(null))
                .waitTicks(10)
                .server(server -> Scenarios.command(server, "tick rate 5"))
                .run(mc -> stamps.setLength(0))
                .capture("film-" + view, 6000)
                .waitTicks(10);
            if (front) {
                // the head stays turned to the camera; the server alone faces ahead, so the bag goes down ahead
                s.server(server -> {
                    ServerPlayer p = Scenarios.sp(server);
                    p.setYRot(0);
                    p.setShiftKeyDown(true);
                    Carry.setDown(p, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(0.5, Scenarios.ground, 1.5), Direction.UP, spot(false).below(), false));
                    p.setShiftKeyDown(false);
                });
            } else setDown(s, far);
            s.waitTicks(30);
            takeUp(s, far);
            s.waitTicks(28)
                .run(mc -> SelfTest.stopCapture(stamps.toString()))
                .server(server -> Scenarios.command(server, "tick rate 20"))
                .until("frames written", 2400, mc -> SelfTest.written())
                .waitTicks(10)
                .run(mc -> {
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                });
        }
    }
}
