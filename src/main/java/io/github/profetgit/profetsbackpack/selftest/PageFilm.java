package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.profetgit.profetsbackpack.bag.BagKeyPayload;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Footage for the project page ({@code --scenes film-hero|film-dyes|film-down|film-gear}), filmed in a natural world
 * from a camera that is a client-side marker entity, so the player stays in the picture. Frames go to
 * frames/&lt;name&gt;/ like every other capture; the fps of each capture is recorded in results.json.
 */
final class PageFilm {
    private PageFilm() {}

    private static int gx, gy, gz;
    private static Marker cam;
    private static Actor actor;
    private static double ax, ay, az, aspeed;
    private static float ayaw, apitch;
    private static boolean asneak;
    private static double cx, cy, cz;
    private static long startTick;

    // ------------------------------------------------------------ world and camera

    static Script build(Script s, String scene) {
        s.run(mc -> createWorld(mc, "pb_film-" + System.currentTimeMillis()))
            .until("world to load", 4800, mc -> mc.player != null && mc.level != null && mc.gui.screen() == null)
            .waitTicks(40)
            .server(PageFilm::findSpot)
            .waitTicks(160)
            .server(srv -> {
                for (String c : new String[]{"gamerule send_command_feedback false", "gamerule advance_time false",
                    "gamerule advance_weather false", "gamerule spawn_mobs false", "weather clear",
                    "forceload add " + (gx - 20) + " " + (gz - 30) + " " + (gx + 50) + " " + (gz + 20)}) {
                    Scenarios.command(srv, c);
                }
            })
            .waitTicks(80)
            .server(srv -> {
                String box = (gx - 8) + " " + (gy + 1) + " " + (gz - 12) + " " + (gx + 40) + " " + (gy + 12) + " " + (gz + 12);
                String strip = (gx - 8) + " " + gy + " " + (gz - 5) + " " + (gx + 40) + " " + gy + " " + (gz + 5);
                for (String c : new String[]{
                    // plants, leaves and trunks off the stage; the ground itself stays as it grew, only a strip is levelled
                    "fill " + box + " minecraft:air replace #minecraft:leaves",
                    "fill " + box + " minecraft:air replace #minecraft:logs",
                    "fill " + box + " minecraft:air replace #minecraft:replaceable",
                    "fill " + box + " minecraft:air replace #minecraft:flowers",
                    "fill " + (gx - 8) + " " + (gy + 1) + " " + (gz - 5) + " " + (gx + 40) + " " + (gy + 8) + " " + (gz + 5) + " minecraft:air",
                    "fill " + strip + " minecraft:grass_block"}) {
                    Scenarios.command(srv, c);
                }
            })
            .run(mc -> {
                mc.options.renderDistance().set(12);
                mc.options.bobView().set(false);
                mc.options.fov().set(45);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            })
            .waitTicks(60);
        switch (scene) {
            case "film-hero" -> hero(s);
            case "film-dyes" -> dyes(s);
            case "film-down" -> down(s);
            case "film-gear" -> gear(s);
            default -> throw new IllegalStateException("unknown film scene " + scene);
        }
        return s;
    }

    private static void createWorld(Minecraft mc, String name) {
        mc.createWorldOpenFlows().createFreshLevel(name,
            new LevelSettings(name, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
            new WorldOptions(42L, true, false), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
    }

    /** The flattest dry grass near the spawn with room for a runway 48 long and 26 wide; the ground is gy, the walking level gy + 1. */
    private static void findSpot(MinecraftServer srv) {
        ServerLevel level = srv.overworld();
        var gen = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int bestScore = Integer.MAX_VALUE;
        // open plains for the page: a wide sky at dusk and grass underfoot
        var plains = level.findClosestBiome3d(h -> h.is(net.minecraft.world.level.biome.Biomes.PLAINS), BlockPos.ZERO, 3200, 32, 64);
        int ox = plains == null ? 0 : plains.getFirst().getX() - 60, oz = plains == null ? 0 : plains.getFirst().getZ();
        int span = plains == null ? 320 : 160;
        SelfTest.record("film biome", plains != null, plains == null ? "no plains" : plains.getFirst().toShortString());
        for (int x = ox - span; x <= ox + span; x += 12) {
            for (int z = oz - span; z <= oz + span; z += 12) {
                int lo = 999, hi = -999;
                boolean dry = true;
                for (int dx = -8; dx <= 40 && dry; dx += 4) {
                    for (int dz = -5; dz <= 5; dz += 2) {
                        int top = gen.getFirstFreeHeight(x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG, level, random);
                        int floor = gen.getFirstFreeHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                        if (top != floor || top < 65) {
                            dry = false;
                            break;
                        }
                        lo = Math.min(lo, top);
                        hi = Math.max(hi, top);
                    }
                }
                if (!dry) continue;
                int score = (hi - lo) * 1000 + (int) Math.sqrt((double) (x - ox) * (x - ox) + (double) (z - oz) * (z - oz));
                if (score < bestScore) {
                    bestScore = score;
                    gx = x;
                    gz = z;
                    gy = lo - 1;
                }
            }
        }
        if (bestScore == Integer.MAX_VALUE) throw new IllegalStateException("no flat dry ground");
        Scenarios.command(srv, "forceload add " + (gx - 20) + " " + (gz - 30) + " " + (gx + 50) + " " + (gz + 20));
        Scenarios.command(srv, "gamemode spectator @p");
        Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 40) + " " + (gz + 0.5));
        SelfTest.record("film spot", true, gx + " " + gy + " " + gz + " range " + bestScore / 1000);
    }

    /** The real ground level once the chunks exist: the grass the runway was levelled onto. */
    private static void settleGround(MinecraftServer srv) {
        ServerLevel level = srv.overworld();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx + 8, gz) - 1;
        gy = y;
    }

    private static void look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        cx = x;
        cy = y;
        cz = z;
        yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
    }

    private static float yaw, pitch;

    /** Puts the camera marker at (cx, cy, cz) looking (yaw, pitch) and makes it the view. */
    private static void apply(Minecraft mc) {
        if (cam == null || cam.isRemoved() || cam.level() != mc.level) {
            actor = null;
            cam = new Marker(EntityTypes.MARKER, mc.level);
            cam.setId(1_900_000);
            cam.snapTo(cx, cy, cz, yaw, pitch);
            mc.level.addEntity(cam);
        }
        // third person back pulls the camera 4 blocks behind its entity, so the marker stands 4 blocks ahead of the view
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        cam.setOldPosAndRot();
        cam.setPos(cx - Math.sin(ry) * Math.cos(rp) * 4, cy - Math.sin(rp) * 4, cz + Math.cos(ry) * Math.cos(rp) * 4);
        cam.setYRot(yaw);
        cam.setXRot(pitch);
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
    }

    /**
     * The game never draws the local player unless it is the camera entity, and the local player only takes input as the
     * camera entity. So the shots film an actor: a client-side player with the user's skin that this code walks, wearing
     * whatever bag the real player wears. The real player is moved to the actor every tick (lantern light, set-down logic).
     */
    /** The actor is moved after the level's tick, so its own step counter would see no movement: it is told how far it went. */
    private static final class Actor extends RemotePlayer {
        float moved;

        Actor(net.minecraft.client.multiplayer.ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        protected void updateWalkAnimation(float distance) {
            super.updateWalkAnimation(moved);
        }
    }

    private static UUID wideId() {
        UUID id;
        long n = 7;
        do {
            id = new UUID(0x5e1dcaa000004000L, n++);
        } while (Math.floorMod(id.hashCode(), 18) != 15);
        return id;
    }

    private static void pushActor(Minecraft mc) {
        if (actor == null || actor.isRemoved() || actor.level() != mc.level) {
            actor = new Actor(mc.level, new GameProfile(wideId(), "Actor"));
            actor.setId(1_900_001);
            actor.setNoGravity(true);
            actor.snapTo(ax, ay, az, ayaw, apitch);
            actor.setOldPosAndRot();
            actor.yBodyRot = actor.yBodyRotO = actor.yHeadRot = actor.yHeadRotO = ayaw;
            mc.level.addEntity(actor);
        }
        actor.moved = (float) aspeed;
        actor.setPos(ax, ay, az);
        actor.setYRot(ayaw);
        actor.yRotO = ayaw;
        actor.setXRot(apitch);
        actor.xRotO = apitch;
        actor.yHeadRot = actor.yHeadRotO = ayaw;
        actor.setSprinting(aspeed > 0.24);
        actor.setShiftKeyDown(asneak);
        actor.setPose(asneak ? Pose.CROUCHING : Pose.STANDING);
        ItemStack worn = Bags.worn(mc.player);
        if (!ItemStack.matches(Bags.worn(actor), worn)) {
            if (worn.isEmpty()) actor.removeAttached(Bags.BACK);
            else actor.setAttached(Bags.BACK, worn.copy());
        }
    }

    /** One tick of the actor walking {@code ayaw} at {@code target} blocks a tick (0.28 is a sprint), the real player follows. */
    private static void actorStep(Minecraft mc, double target) {
        aspeed += (target - aspeed) * 0.38;
        if (target == 0 && aspeed < 0.004) aspeed = 0;
        ax -= Math.sin(Math.toRadians(ayaw)) * aspeed;
        az += Math.cos(Math.toRadians(ayaw)) * aspeed;
        pushActor(mc);
        MinecraftServer srv = mc.getSingleplayerServer();
        String at = ax + " " + ay + " " + az + " " + ayaw + " " + apitch;
        if (!at.equals(lastAt)) {
            lastAt = at;
            srv.execute(() -> Scenarios.command(srv, "tp @p " + at));
        }
    }

    private static String lastAt = "";

    private static void actorStart(Minecraft mc, float yaw, float pitch) {
        ax = gx + 0.5;
        ay = gy + 1;
        az = gz + 0.5;
        ayaw = yaw;
        apitch = pitch;
        aspeed = 0;
        asneak = false;
        lastAt = "";
        pushActor(mc);
    }

    private static void snap(Minecraft mc) {
        apply(mc);
        cam.setOldPosAndRot();
    }

    private static void key(Minecraft mc, int code) {
        KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(code));
    }

    private static void sneak(Script s, boolean on) {
        s.run(mc -> mc.options.keyShift.setDown(on));
    }

    private static Path framesDir(String name) {
        return Path.of(System.getProperty("profets_backpack.selftest", "."), "frames", name);
    }

    /** Starts a capture of {@code frames} frames and notes the game time, so the fps can be worked out when it ends. */
    private static void film(Script s, String name, int frames) {
        s.run(mc -> startTick = mc.level.getGameTime()).capture(name, frames);
    }

    private static void filmEnd(Script s, String name, int frames) {
        s.until(name + " frames taken", 1200, mc -> !SelfTest.capturing())
            .run(mc -> {
                long ticks = mc.level.getGameTime() - startTick;
                SelfTest.record("film " + name, true, frames + " frames in " + ticks + " ticks = " + String.format("%.1f", frames / (ticks / 20.0)) + " fps");
            })
            .until(name + " frames written", 2400, mc -> {
                try (Stream<Path> files = Files.list(framesDir(name))) {
                    return files.count() >= frames;
                } catch (IOException e) {
                    return false;
                }
            });
    }

    private static void clean(MinecraftServer srv, ItemStack bag) {
        ServerPlayer p = Scenarios.sp(srv);
        p.closeContainer();
        Scenarios.command(srv, "gamemode " + (bag == null ? "spectator" : "survival") + " @p");
        p.removeAttached(Bags.BACK);
        p.getInventory().clearContent();
        ServerLevel level = srv.overworld();
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(80)).forEach(ItemEntity::discard);
        if (bag != null) p.setAttached(Bags.BACK, bag);
    }

    private static ItemStack bag(Tier tier, DyeColor colour, boolean lantern) {
        ItemStack bag = new ItemStack(Bags.item(tier));
        if (colour != null) bag.set(Bags.COLOR, colour);
        if (lantern) bag.set(Bags.LANTERN, ItemContainerContents.fromItems(List.of(new ItemStack(Items.LANTERN))));
        return bag;
    }

    // ------------------------------------------------------------ hero: run and stop, lantern swinging

    private static void hero(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, bag(Tier.NETHERITE, null, true));
            Scenarios.command(srv, "time set 12300");
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " -90 0");
        }).waitTicks(60)
            .run(mc -> {
                actorStart(mc, -90, 0);
                look(ax + 1.4, gy + 2.2, gz + 0.5 - 4.3, ax + 1.4, gy + 2.0, gz + 0.5);
                snap(mc);
            }).waitTicks(140);
        film(s, "hero", 345);
        s.each(6, mc -> heroTick(mc, 0))
            .each(54, mc -> heroTick(mc, 0.28))
            .each(56, mc -> heroTick(mc, 0));
        filmEnd(s, "hero", 345);
    }

    private static void heroTick(Minecraft mc, double target) {
        actorStep(mc, target);
        double tx = ax + 1.4 + aspeed * 4;
        double nx = cx + (tx - cx) * 0.11;
        look(nx, gy + 2.2, gz + 0.5 - 4.3, nx, gy + 2.0, gz + 0.5);
        apply(mc);
    }

    // ------------------------------------------------------------ dyes: sixteen colours of each tier

    private static final DyeColor[] DYES = DyeColor.values();

    private static void dyes(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 10800");
            Tier[] tiers = {Tier.LEATHER, Tier.IRON, Tier.NETHERITE};
            for (int t = 0; t < 3; t++) {
                for (int c = 0; c < 16; c++) {
                    String id = "profets_backpack:" + tiers[t].name().toLowerCase() + "_backpack";
                    Scenarios.command(srv, "setblock " + (gx - 8 + c) + " " + (gy + 1) + " " + (gz - t * 2) + " " + id
                        + "[facing=south]{bag:{id:\"" + id + "\",count:1,components:{\"profets_backpack:color\":\"" + DYES[c].getName() + "\"}}}");
                }
            }
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
        }).waitTicks(40)
            .run(mc -> {
                look(gx - 5.0, gy + 3.4, gz + 4.2, gx - 4.7, gy + 1.5, gz - 1.6);
                snap(mc);
            }).waitTicks(160);
        film(s, "dyes", 330);
        s.each(110, mc -> {
            double t = (mc.level.getGameTime() - startTick) / 110.0;
            double e = t * t * (3 - 2 * t);
            double x = gx - 5.0 + e * 9.4;
            look(x, gy + 3.4, gz + 4.2, x + 0.3, gy + 1.5, gz - 1.6);
            apply(mc);
        });
        filmEnd(s, "dyes", 330);
    }

    // ------------------------------------------------------------ down: set the bag down, it opens, items go in

    private static void down(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, bag(Tier.IRON, null, true));
            Scenarios.command(srv, "time set 11200");
            ServerPlayer p = Scenarios.sp(srv);
            p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 12));
            p.getInventory().setItem(1, new ItemStack(Items.GOLDEN_CARROT, 24));
            p.getInventory().setItem(2, new ItemStack(Items.IRON_INGOT, 40));
            p.getInventory().setSelectedSlot(8);
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " -90 40");
        }).waitTicks(60)
            .run(mc -> {
                mc.options.guiScale().set(3);
                mc.resizeGui();
                actorStart(mc, -90, 40);
                look(gx - 2.6, gy + 2.5, gz - 4.0, gx + 0.8, gy + 1.5, gz + 0.3);
                snap(mc);
            }).waitTicks(120);
        film(s, "down", 270);
        s.each(8, PageFilm::idle)
            .run(mc -> asneak = true).each(8, PageFilm::idle)
            .run(mc -> ClientPlayNetworking.send(new BagKeyPayload(true))).each(6, PageFilm::idle)
            .run(mc -> asneak = false).each(14, PageFilm::idle)
            .run(mc -> {
                BlockPos spot = new BlockPos(gx + 1, gy + 1, gz);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(spot), Direction.UP, spot, false));
            }).each(10, PageFilm::idle);
        for (int i = 0; i < 3; i++) {
            int slot = 54 + i;
            s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player))
                .each(7, PageFilm::idle);
        }
        s.each(14, PageFilm::idle)
            .run(mc -> mc.player.closeContainer()).each(26, PageFilm::idle);
        filmEnd(s, "down", 270);
    }

    private static void idle(Minecraft mc) {
        actorStep(mc, 0);
        apply(mc);
    }

    // ------------------------------------------------------------ gear: the magnet pulls the drops in

    private static void gear(Script s) {
        s.server(srv -> {
            settleGround(srv);
            ItemStack bag = bag(Tier.NETHERITE, null, true);
            bag.set(Bags.GADGETS, ItemContainerContents.fromItems(List.of(new ItemStack(Gadgets.MAGNET))));
            clean(srv, bag);
            Scenarios.command(srv, "time set 11200");
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " -90 0");
        }).waitTicks(60)
            .run(mc -> {
                actorStart(mc, -90, 0);
                look(gx - 1.6, gy + 2.5, gz - 4.0, gx + 0.7, gy + 1.5, gz + 0.6);
                snap(mc);
            }).waitTicks(120);
        film(s, "gear", 330);
        s.each(12, PageFilm::idle);
        for (int wave = 0; wave < 3; wave++) {
            int w = wave;
            s.server(srv -> {
                ServerLevel level = srv.overworld();
                net.minecraft.world.item.Item[] kinds = {Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.APPLE, Items.IRON_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.COAL, Items.BREAD};
                for (int i = 0; i < 5; i++) {
                    double a = Math.PI * (0.08 + 0.84 * (i + 0.5 * (w % 2)) / 5.0);
                    double r = 3.4 + ((i + w) % 3) * 0.55;
                    ItemEntity e = new ItemEntity(level, gx + 0.5 + Math.cos(a) * r, gy + 1.3, gz + 0.5 + Math.sin(a) * r,
                        new ItemStack(kinds[(i + w * 3) % kinds.length], 1 + (i + w) % 3));
                    e.setDeltaMovement(0, 0.1, 0);
                    e.setPickUpDelay(0);
                    level.addFreshEntity(e);
                }
            }).each(34, PageFilm::idle);
        }
        s.each(8, PageFilm::idle);
        filmEnd(s, "gear", 330);
    }
}
