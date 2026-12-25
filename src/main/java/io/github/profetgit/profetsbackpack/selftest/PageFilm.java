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

    /** In the set, hero and down are turned by half a turn: their cameras stand south and look north into the grove. */
    private static final String SET = java.util.Objects.requireNonNullElse(System.getenv("PB_FILM_SET"), "");
    private static final int D = SET.startsWith("/") ? -1 : 1;
    private static final int TIME = D < 0 ? 11000 : 0;

    // ------------------------------------------------------------ world and camera

    /** A film set made with scene-craft (PB_FILM_SET=<exported world>), else a plain in a fresh world. */

    static Script build(Script s, String scene) {
        close = false;
        if (SET.startsWith("/")) {
            s.run(mc -> openSet(mc, scene.substring(5)))
                .until("the set to load", 4800, mc -> mc.player != null && mc.level != null && mc.gui.screen() == null)
                .waitTicks(40)
                .server(srv -> {
                    for (String c : new String[]{"gamerule send_command_feedback false", "gamerule advance_time false", "gamerule advance_weather false",
                        "gamerule spawn_mobs false", "weather clear", "kill @e[type=!player]", "gamemode spectator @p",
                        "tp @p " + (gx + 0.5) + " " + (gy + 14) + " " + (gz + 0.5)}) Scenarios.command(srv, c);
                }).waitTicks(100);
        } else plain(s);
        s.run(mc -> {
            mc.options.renderDistance().set(12);
            mc.options.bobView().set(false);
            mc.options.fov().set(45);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        }).waitTicks(60);
        return scene(s, scene);
    }

    /** Copies the set into the saves, opens it, and stands the scene where the set's marker of the same name is. */
    private static void openSet(Minecraft mc, String scene) {
        Path set = Path.of(SET), to = mc.getLevelSource().getBaseDir().resolve("pb_set-" + System.currentTimeMillis());
        try (Stream<Path> files = Files.walk(set)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                if (!p.getFileName().toString().equals("session.lock")) Files.copy(p, to.resolve(set.relativize(p).toString()));
            }
            var at = com.google.gson.JsonParser.parseString(Files.readString(set.resolveSibling("markers.json"))).getAsJsonObject();
            var pos = find(at, java.util.Map.of("eyes", "down", "sizes", "dyes").getOrDefault(scene, scene)).getAsJsonArray();
            gx = (int) Math.floor(pos.get(0).getAsDouble());
            gy = (int) Math.floor(pos.get(1).getAsDouble()) - 1;
            gz = (int) Math.floor(pos.get(2).getAsDouble());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        SelfTest.record("film spot", true, gx + " " + gy + " " + gz + " in the set");
        mc.createWorldOpenFlows().openWorld(to.getFileName().toString(), () -> {});
    }

    private static com.google.gson.JsonElement find(com.google.gson.JsonObject in, String name) {
        if (in.has(name)) {
            var hit = in.get(name);
            return hit.isJsonObject() ? hit.getAsJsonObject().get("pos") : hit;
        }
        for (var e : in.entrySet()) {
            if (e.getValue().isJsonObject()) {
                var hit = find(e.getValue().getAsJsonObject(), name);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static void plain(Script s) {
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
            });
    }

    private static Script scene(Script s, String scene) {
        switch (scene) {
            case "film-hero" -> hero(s);
            case "film-dyes" -> dyes(s);
            case "film-down" -> down(s);
            case "film-eyes" -> eyes(s);
            case "film-sizes" -> sizes(s);
            case "film-gear" -> gear(s);
            case "film-look" -> look(s);
            case "film-camp" -> camp(s);
            case "film-pets" -> pets(s);
            case "film-poke" -> poke(s);
            case "film-hold" -> hold(s);
            case "film-bed" -> bed(s);
            case "film-nap" -> nap(s, Tier.IRON);
            case "film-napred" -> nap(s, Tier.NETHERITE);
            case "film-stand" -> stands(s);
            case "film-strap" -> strap(s);
            case "film-moves" -> moves(s);
            case "film-run" -> run(s);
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
        if (SET.startsWith("/")) return;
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
    private static boolean close;

    /** Puts the camera marker at (cx, cy, cz) looking (yaw, pitch) and makes it the view. */
    private static void apply(Minecraft mc) {
        if (cam == null || cam.isRemoved() || cam.level() != mc.level) {
            actor = null;
            cam = new Marker(EntityTypes.MARKER, mc.level);
            cam.setId(1_900_000);
            cam.snapTo(cx, cy, cz, yaw, pitch);
            mc.level.addEntity(cam);
        }
        // third person back pulls the camera 4 blocks behind its entity, so the marker stands 4 blocks ahead of the view;
        // it also stops at blocks in between, so the close shots are first person from the marker itself
        double ahead = close ? 0 : 4;
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        cam.setOldPosAndRot();
        cam.setPos(cx - Math.sin(ry) * Math.cos(rp) * ahead, cy - Math.sin(rp) * ahead, cz + Math.cos(ry) * Math.cos(rp) * ahead);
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
        Vec3 goal;

        Actor(net.minecraft.client.multiplayer.ClientLevel level, GameProfile profile) {
            super(level, profile);
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7f); // the skin's outer layer, off by default
        }

        @Override
        protected void updateWalkAnimation(float distance) {
            super.updateWalkAnimation(moved);
        }

        /** Moves inside its own tick, like a real player seen by others: animation mods read the speed from that. */
        @Override
        public void aiStep() {
            Vec3 was = position();
            if (goal != null) setPos(goal);
            super.aiStep();
            if (goal != null) {
                setPos(goal);
                setDeltaMovement(goal.subtract(was));
            }
            setOnGround(true);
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
        actor.goal = new Vec3(ax, ay, az);
        actor.setOnGround(true);
        actor.setYRot(ayaw);
        actor.yRotO = ayaw;
        actor.setXRot(apitch);
        actor.xRotO = apitch;
        actor.yHeadRot = actor.yHeadRotO = ayaw;
        actor.setSprinting(aspeed > 0.24);
        actor.setShiftKeyDown(asneak);
        actor.setPose(asneak ? Pose.CROUCHING : Pose.STANDING);
        ItemStack worn = Bags.worn(mc.player);
        if (--own < 0 && !ItemStack.matches(Bags.worn(actor), worn)) {
            if (worn.isEmpty()) Bags.put(actor, ItemStack.EMPTY);
            else Bags.put(actor, worn.copy());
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
        Bags.put(p, ItemStack.EMPTY);
        p.getInventory().clearContent();
        ServerLevel level = srv.overworld();
        level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(80)).forEach(ItemEntity::discard);
        if (bag != null) Bags.put(p, bag);
    }

    private static ItemStack bag(Tier tier, DyeColor colour, boolean lantern) {
        ItemStack bag = new ItemStack(Bags.item(tier));
        if (colour != null) Bags.COLOR.set(bag, colour);
        if (lantern) Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
        return bag;
    }

    // ------------------------------------------------------------ hero: run and stop, lantern swinging

    private static void hero(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, bag(Tier.NETHERITE, null, true));
            Scenarios.command(srv, "time set " + (TIME > 0 ? TIME : 12300));
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " " + -90 * D + " 0");
        }).waitTicks(60)
            .run(mc -> {
                actorStart(mc, -90 * D, 0);
                look(ax - 1.8 * D, gy + 2.45, gz + 0.5 - 3.7 * D, ax + 0.8 * D, gy + 2.0, gz + 0.5);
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
        double tx = ax + (-1.8 + aspeed * 4) * D;
        double nx = cx + (tx - cx) * 0.11;
        look(nx, gy + 2.45, gz + 0.5 - 3.7 * D, nx + 2.6 * D, gy + 2.0, gz + 0.5);
        apply(mc);
    }

    // ------------------------------------------------------------ dyes: sixteen colours of each tier

    private static final DyeColor[] DYES = DyeColor.values();

    private static void dyes(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set " + (TIME > 0 ? TIME : 10800));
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

    // ------------------------------------------------------------ down: swing the bag off, it opens, items go in, back on it goes

    /** Ticks in which the actor's bag is its own and not a copy of the player's: a move has just begun. */
    private static int own;

    /** Filmed slowed down, a time stamp to every frame, so no frame of a move is missed; dev/moves/film.py cuts it to real speed. */
    private static void slow(Script s, String name) {
        s.run(mc -> mc.options.framerateLimit().set(30))
            .server(srv -> Scenarios.command(srv, "tick rate 8")).waitTicks(2)
            .run(mc -> MoveScenes.stamps.setLength(0)).capture(name, 6000);
    }

    private static void slowEnd(Script s, String name) {
        s.run(mc -> SelfTest.stopCapture(MoveScenes.stamps.toString()))
            .server(srv -> Scenarios.command(srv, "tick rate 20"))
            .until(name + " frames written", 4800, mc -> SelfTest.written())
            .run(mc -> SelfTest.record("film " + name, true, MoveScenes.stamps.toString().lines().count() + " frames"));
    }

    private static BlockPos ahead() {
        return new BlockPos(gx + 1, gy + 1, gz);
    }

    /** The real player does it unseen; the actor shows it, from the same tick on. */
    private static void actorMove(Minecraft mc, boolean up) {
        BlockPos at = ahead();
        ItemStack bag = up ? ((io.github.profetgit.profetsbackpack.bag.BagBlockEntity) mc.level.getBlockEntity(at)).bag().copy() : Bags.worn(actor).copy();
        own = 8;
        Bags.put(actor, up ? bag.copy() : ItemStack.EMPTY);
        if (!up) mc.level.setBlockAndUpdate(at, Bags.block(Tier.IRON).defaultBlockState()
            .setValue(io.github.profetgit.profetsbackpack.bag.BagBlock.FACING, Direction.WEST));
        io.github.profetgit.profetsbackpack.client.moves.Moves.start(
            new io.github.profetgit.profetsbackpack.bag.BagMovePayload(actor.getId(), up, at, Direction.WEST.toYRot(), bag));
    }

    private static void down(Script s) {
        s.server(srv -> {
            settleGround(srv);
            // the lantern would hang on the far side, only its light would show and blot out the shadow
            ItemStack bag = bag(Tier.IRON, null, false);
            Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
            clean(srv, bag);
            Scenarios.command(srv, "time set " + (TIME > 0 ? TIME : 11200));
            Scenarios.command(srv, "effect give @p minecraft:invisibility infinite 0 true");
            ServerPlayer p = Scenarios.sp(srv);
            p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 12));
            p.getInventory().setItem(1, new ItemStack(Items.GOLDEN_CARROT, 24));
            p.getInventory().setItem(2, new ItemStack(Items.IRON_INGOT, 40));
            p.getInventory().setSelectedSlot(8);
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " -90 12");
        }).waitTicks(60)
            .run(mc -> {
                mc.options.guiScale().set(4);
                mc.resizeGui();
                closeUp(mc);
                mc.options.fov().set(40);
                actorStart(mc, -90, 12);
                look(gx + 2.3, gy + 2.35, gz + 4.5, gx + 0.95, gy + 1.78, gz + 0.5);
                snap(mc);
            }).waitTicks(120);
        slow(s, "down");
        s.each(8, PageFilm::idle)
            .run(mc -> asneak = true).each(4, PageFilm::idle)
            .run(mc -> {
                actorMove(mc, false);
                io.github.profetgit.profetsbackpack.platform.Platform.get().toServer(new BagKeyPayload(true));
            }).each(2, PageFilm::idle)
            .run(mc -> asneak = false).each(25, PageFilm::idle)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ahead()), Direction.UP, ahead(), false)))
            .each(9, PageFilm::idle);
        for (int i = 0; i < 3; i++) {
            int slot = 54 + i;
            s.run(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player))
                .each(5, PageFilm::idle);
        }
        s.each(6, PageFilm::idle)
            .run(mc -> mc.player.closeContainer()).each(18, PageFilm::idle)
            .run(mc -> asneak = true).each(4, PageFilm::idle)
            .run(mc -> actorMove(mc, true))
            .server(srv -> {
                ServerPlayer p = Scenarios.sp(srv);
                p.setShiftKeyDown(true);
                p.gameMode.useItemOn(p, srv.overworld(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ahead()), Direction.UP, ahead(), false));
                p.setShiftKeyDown(false);
            })
            .run(mc -> asneak = false).each(33, PageFilm::idle);
        slowEnd(s, "down");
    }

    // ------------------------------------------------------------ eyes: the same through your own eyes, near and then as a toss

    private static double lookFrom, lookTo, lookAt, lookTakes;

    /** Turns the head to {@code pitch} over {@code ticks}, smoothly in every frame. */
    private static void nod(Script s, double pitch, double ticks) {
        s.run(mc -> {
            lookFrom = mc.player.getXRot();
            lookTo = pitch;
            lookTakes = ticks;
            lookAt = io.github.profetgit.profetsbackpack.client.moves.Moves.now();
        });
    }

    private static void nodding(Minecraft mc) {
        double t = Math.clamp((io.github.profetgit.profetsbackpack.client.moves.Moves.now() - lookAt) / lookTakes, 0, 1);
        mc.player.setXRot((float) (lookFrom + (lookTo - lookFrom) * t * t * (3 - 2 * t)));
    }

    /** A sneaking click with the empty hand on the block or bag at {@code z} blocks ahead. */
    private static void click(Script s, int z, boolean ground) {
        s.run(mc -> mc.options.keyShift.setDown(true)).waitTicks(4)
            .run(mc -> {
                BlockPos at = new BlockPos(gx, gy + (ground ? 0 : 1), gz - z);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, ground ? 0.5 : -0.1, 0), Direction.UP, at, false));
            }).waitTicks(1)
            .run(mc -> mc.options.keyShift.setDown(false));
    }

    private static void eyes(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, bag(Tier.LEATHER, null, true));
            Scenarios.command(srv, "time set " + (TIME > 0 ? TIME : 11200));
            Scenarios.command(srv, "gamemode creative @p");
            StringBuilder there = new StringBuilder();
            for (int z = 0; z < 5; z++) for (int y = -1; y < 3; y++) there.append(srv.overworld().getBlockState(new BlockPos(gx, gy + y, gz - z)).getBlock().getName().getString()).append(y == 2 ? "; " : ", ");
            SelfTest.record("film ground", true, there.toString());
            for (int z = 1; z < 4; z++) {
                Scenarios.command(srv, "setblock " + gx + " " + gy + " " + (gz - z) + " grass_block");
                Scenarios.command(srv, "setblock " + gx + " " + (gy + 1) + " " + (gz - z) + " air");
            }
            Scenarios.sp(srv).getInventory().setSelectedSlot(4);
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " 180 40");
        }).waitTicks(20).run(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setCameraEntity(mc.player);
            mc.options.fov().set(70);
            if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); // without it the game draws no hands
            mc.gui.setScreen(null);
        }).waitTicks(140);
        nod(s, 40, 1);
        s.run(mc -> MoveScenes.eachFrame = PageFilm::nodding);
        slow(s, "eyes");
        s.waitTicks(8);
        click(s, 1, true);
        s.waitTicks(23);
        click(s, 1, false);
        s.waitTicks(22);
        nod(s, 27, 9);
        s.waitTicks(7);
        click(s, 3, true);
        s.waitTicks(27);
        click(s, 3, false);
        s.waitTicks(20);
        nod(s, 40, 9);
        s.waitTicks(14);
        slowEnd(s, "eyes");
        s.run(mc -> MoveScenes.eachFrame = null);
    }

    /** Every size in every dye, in one picture. */
    private static void sizes(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set " + (TIME > 0 ? TIME : 10800));
            for (int t = 0; t < 3; t++) for (int c = 0; c < 16; c++) stand(srv, gx - 8 + c, gz - t * 2, TIERS[t], DYES[c], false, false);
            for (int c = 0; c < 16; c++) stand(srv, gx - 6 + c % 4, gz + 4 + c / 4, TIERS[(c + c / 4) % 3], DYES[c], false, false);
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
        }).run(mc -> {
            closeUp(mc);
            mc.options.fov().set(45);
        }).waitTicks(140);
        still(s, "sizes-all", 0, 7.5, 8.5, -0.6);
        still(s, "sizes-low", 0, 4.6, 9.5, -0.2);
        s.run(mc -> {
            look(gx - 4, gy + 5.6, gz + 12.2, gx - 4, gy + 1.1, gz + 5.9);
            snap(mc);
        }).waitTicks(6).capture("sizes-square", 1).waitTicks(4);
        s.server(srv -> {
            for (int c = 0; c < 16; c++) Scenarios.command(srv, "setblock " + (gx - 6 + c % 4) + " " + (gy + 1) + " " + (gz + 4 + c / 4) + " air");
            for (int t = 0; t < 3; t++) stand(srv, gx - 1 + t, gz + 4, TIERS[t], null, true, false);
        }).run(mc -> {
            look(gx + 0.5, gy + 2.4, gz + 8.0, gx + 0.5, gy + 1.45, gz + 4.5);
            snap(mc);
        }).waitTicks(40).capture("sizes-three", 1).waitTicks(4);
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
            Bags.GADGETS.set(bag, List.of(new ItemStack(Gadgets.MAGNET)));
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

    // ------------------------------------------------------------ look and moves: the art check, every tier up close

    private static final Tier[] TIERS = {Tier.LEATHER, Tier.IRON, Tier.NETHERITE};

    private static void stand(MinecraftServer srv, int x, Tier tier, DyeColor colour, boolean lantern, boolean open) {
        stand(srv, x, gz, tier, colour, lantern, open);
    }

    private static void stand(MinecraftServer srv, int x, int z, Tier tier, DyeColor colour, boolean lantern, boolean open) {
        String id = "profets_backpack:" + tier.name().toLowerCase() + "_backpack";
        String comp = colour == null ? "" : "\"profets_backpack:color\":\"" + colour.getName() + "\"";
        if (lantern) comp += (comp.isEmpty() ? "" : ",") + "\"profets_backpack:lantern\":[{slot:0,item:{id:\"minecraft:lantern\",count:1}}]";
        Scenarios.command(srv, "setblock " + x + " " + (gy + 1) + " " + z + " air");
        Scenarios.command(srv, "setblock " + x + " " + (gy + 1) + " " + z + " " + id + "[facing=south,open=" + open + "]{placed_at:"
            + srv.overworld().getGameTime() + "L,bag:{id:\"" + id
            + "\",count:1,components:{" + comp + "}}}");
    }

    private static void closeUp(Minecraft mc) {
        close = true;
        mc.options.fov().set(30);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
    }

    /** One still from (x, y, z) offsets around the middle bag, looking at the row's middle. */
    private static void still(Script s, String name, double x, double y, double z, double ty) {
        s.run(mc -> {
            look(gx + 0.5 + x, gy + 1 + y, gz + 0.5 + z, gx + 0.5, gy + 1 + ty, gz + 0.5);
            snap(mc);
        }).waitTicks(6).capture(name, 1).waitTicks(4);
    }

    private static void look(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 9000");
            for (int t = 0; t < 3; t++) stand(srv, gx - 1 + t, TIERS[t], null, false, false);
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
        }).run(PageFilm::closeUp).waitTicks(100);
        still(s, "look-front", 0, 0.9, 4.2, 0.35);
        still(s, "look-angle", 2.6, 1.5, 3.4, 0.35);
        still(s, "look-back", -2.4, 1.3, -3.5, 0.35);
        still(s, "look-top", 0, 4.0, 1.6, 0.35);
        s.server(srv -> {
            for (int t = 0; t < 3; t++) stand(srv, gx - 1 + t, TIERS[t], null, true, true);
        }).waitTicks(60);
        still(s, "look-open-front", 0, 2.2, 3.8, 0.45);
        still(s, "look-open-angle", 2.8, 1.5, 3.2, 0.45);
        still(s, "look-open-back", -2.4, 1.3, -3.5, 0.45);
        // from the side with the lid open and nothing on the hook, then next to the game's own blocks, then every dye
        s.server(srv -> {
            for (int t = 0; t < 3; t++) stand(srv, gx - 1 + t, TIERS[t], null, false, t == 1);
            for (int t = 0; t < 3; t += 2) Scenarios.command(srv, "setblock " + (gx - 1 + t) + " " + (gy + 1) + " " + gz + " air");
        }).waitTicks(40);
        still(s, "look-open-side", 3.4, 0.6, 0.2, 0.45);
        s.server(srv -> {
            stand(srv, gx - 1, Tier.LEATHER, null, false, false);
            stand(srv, gx, Tier.IRON, null, false, false);
            stand(srv, gx + 1, Tier.NETHERITE, null, false, false);
            Scenarios.command(srv, "setblock " + (gx - 2) + " " + (gy + 1) + " " + gz + " chest[facing=south]");
            Scenarios.command(srv, "setblock " + (gx + 2) + " " + (gy + 1) + " " + gz + " barrel[facing=south]");
        }).waitTicks(40);
        still(s, "look-near", 0.8, 2.2, 6.4, 0.4);
        s.server(srv -> {
            for (int x = -4; x < 4; x++) {
                Scenarios.command(srv, "setblock " + (gx + x) + " " + (gy + 1) + " " + gz + " air");
                stand(srv, gx + x, gz + 1, TIERS[(x + 4) % 3], DyeColor.byId(x + 4), false, false);
                stand(srv, gx + x, gz - 1, TIERS[(x + 5) % 3], DyeColor.byId(x + 12), false, false);
            }
        }).waitTicks(40);
        still(s, "look-dyes", -0.5, 4.4, 9.6, 0.1);
        // the icons, in frames on a wall: the three undyed ones on top, then the sixteen dyes
        s.server(srv -> {
            for (int x = -4; x < 4; x++) {
                for (int z = -1; z < 2; z++) Scenarios.command(srv, "setblock " + (gx + x) + " " + (gy + 1) + " " + (gz + z) + " air");
                for (int y = 1; y < 4; y++) {
                    Scenarios.command(srv, "setblock " + (gx + x) + " " + (gy + y) + " " + (gz - 1) + " stone");
                    if (y == 3 && (x < -2 || x > 0)) continue;
                    Tier tier = y == 3 ? TIERS[x + 2] : TIERS[(x + 4 + y) % 3];
                    String id = "profets_backpack:" + tier.name().toLowerCase() + "_backpack";
                    String comp = y == 3 ? "" : "\"profets_backpack:color\":\"" + DyeColor.byId(x + 4 + (y == 2 ? 0 : 8)).getName() + "\"";
                    Scenarios.command(srv, "summon item_frame " + (gx + x) + " " + (gy + y) + " " + gz
                        + " {Facing:3b,Invisible:1b,Tags:[\"look\"],Item:{id:\"" + id + "\",count:1,components:{" + comp + "}}}");
                }
            }
        }).waitTicks(40);
        still(s, "look-icons", -0.5, 1.5, 7.6, 1.5);
        s.server(srv -> {
            Scenarios.command(srv, "kill @e[type=item_frame,tag=look]");
            for (int x = -4; x < 4; x++) for (int y = 1; y < 4; y++)
                Scenarios.command(srv, "setblock " + (gx + x) + " " + (gy + y) + " " + (gz - 1) + " air");
        });
        for (int t = 0; t < 3; t++) {
            Tier tier = TIERS[t];
            String n = tier.name().toLowerCase();
            s.server(srv -> {
                clean(srv, bag(tier, null, true));
                Scenarios.command(srv, "gamemode creative @p");
            }).run(mc -> actorStart(mc, 0, 0)).waitTicks(4).each(16, mc -> actorStep(mc, 0));
            worn(s, "look-worn-" + n + "-back", 0.9, 1.7, -3.2);
            worn(s, "look-worn-" + n + "-side", 3.4, 1.5, -0.7);
            worn(s, "look-worn-" + n + "-front", -1.0, 1.6, 3.2);
            s.run(mc -> actor.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)));
            worn(s, "look-armour-" + n + "-side", 3.4, 1.5, -0.7);
            worn(s, "look-armour-" + n + "-front", -1.0, 1.6, 3.2);
        }
    }

    private static void worn(Script s, String name, double x, double y, double z) {
        s.run(mc -> {
            look(gx + 0.5 + x, gy + 1 + y, gz + 0.5 + z, gx + 0.5, gy + 2.05, gz + 0.5);
            snap(mc);
        }).each(6, mc -> actorStep(mc, 0)).capture(name, 1).each(4, mc -> actorStep(mc, 0));
    }

    private static final List<BlockPos> LOST = new java.util.ArrayList<>();

    /** Camps the world made by itself: how many hold a bag, what is inside, and a picture of the first three. */
    private static void camp(Script s) {
        s.server(srv -> {
            ServerLevel level = srv.overworld();
            java.util.Set<BlockPos> camps = new java.util.LinkedHashSet<>();
            for (int i = 0; i < 40 && camps.size() < 14; i++) {
                BlockPos from = new BlockPos((i % 7 - 3) * 1000, 64, (i / 7 - 3) * 1000);
                BlockPos at = level.findNearestMapStructure(net.minecraft.tags.StructureTags.ABANDONED_CAMP, from, 30, false);
                if (at != null) camps.add(at);
            }
            StringBuilder found = new StringBuilder();
            for (BlockPos at : camps) {
                for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) {
                    var chunk = level.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz);
                    chunk.getBlockEntities().forEach((pos, entity) -> {
                        if (!(entity instanceof io.github.profetgit.profetsbackpack.bag.BagBlockEntity bag)) return;
                        LOST.add(pos);
                        found.append(pos.toShortString()).append(' ').append(bag.tier()).append(' ').append(Bags.color(bag.bag())).append(':');
                        for (int i = 0; i < bag.getContainerSize(); i++) if (!bag.getItem(i).isEmpty()) found.append(' ').append(bag.getItem(i));
                        found.append("; ");
                    });
                }
            }
            SelfTest.record("lost bags in camps", !LOST.isEmpty() && LOST.size() <= camps.size(), LOST.size() + " bags in " + camps.size() + " camps: " + found);
            Scenarios.command(srv, "gamemode spectator @p");
            Scenarios.command(srv, "time set 9000");
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            s.server(srv -> {
                BlockPos at = LOST.get(n % LOST.size());
                Direction front = srv.overworld().getBlockState(at).getValue(io.github.profetgit.profetsbackpack.bag.BagBlock.FACING);
                // over the fire, looking back at the bag from its front left
                double x = at.getX() + 0.5 + front.getStepX() * 5 + front.getStepZ() * 2.5, z = at.getZ() + 0.5 + front.getStepZ() * 5 - front.getStepX() * 2.5;
                Scenarios.command(srv, "tp @p " + x + " " + (at.getY() + 1.4) + " " + z + " facing " + (at.getX() + 0.5) + " " + (at.getY() + 0.6) + " " + (at.getZ() + 0.5));
            }).run(mc -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(70);
            }).waitTicks(140).capture("camp-" + n, 1).waitTicks(4);
        }
    }

    /** A tool strapped to each bag: worn from three sides, set down, and in a sprint. */
    private static void strap(Script s) {
        net.minecraft.world.item.Item[] tools = {Items.IRON_PICKAXE, Items.DIAMOND_AXE, Items.NETHERITE_SWORD};
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 9000");
            for (int t = 0; t < 3; t++) {
                stand(srv, gx - 2 + t * 2, TIERS[t], null, true, t == 1);
                var entity = (io.github.profetgit.profetsbackpack.bag.BagBlockEntity) srv.overworld().getBlockEntity(new BlockPos(gx - 2 + t * 2, gy + 1, gz));
                Bags.TOOL.set(entity.bag(), List.of(new ItemStack(tools[t])));
                srv.overworld().sendBlockUpdated(entity.getBlockPos(), entity.getBlockState(), entity.getBlockState(), 2);
            }
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
        }).run(PageFilm::closeUp).waitTicks(100);
        still(s, "strap-placed-front", -3.0, 1.7, 6.6, 0.45);
        still(s, "strap-placed-other", 3.0, 1.7, 6.6, 0.45);
        s.server(srv -> { for (int t = 0; t < 3; t++) Scenarios.command(srv, "setblock " + (gx - 2 + t * 2) + " " + (gy + 1) + " " + gz + " air"); });
        for (int t = 0; t < 3; t++) {
            Tier tier = TIERS[t];
            net.minecraft.world.item.Item tool = tools[t];
            String n = tier.name().toLowerCase();
            s.server(srv -> {
                ItemStack bag = bag(tier, null, true);
                Bags.TOOL.set(bag, List.of(new ItemStack(tool)));
                clean(srv, bag);
                Scenarios.command(srv, "gamemode creative @p");
            }).run(mc -> actorStart(mc, 0, 0)).waitTicks(4).each(16, mc -> actorStep(mc, 0));
            worn(s, "strap-" + n + "-back", 1.2, 1.9, -4.2);
            worn(s, "strap-" + n + "-side", -4.4, 1.6, -0.9);
            worn(s, "strap-" + n + "-front", -1.8, 1.8, 4.2);
            s.run(mc -> {
                actorStart(mc, -90, 0);
                runLook(mc);
                snap(mc);
            }).each(20, mc -> strapTick(mc, 0));
            film(s, "strap-run-" + n, 130);
            s.each(4, mc -> strapTick(mc, 0)).each(26, mc -> strapTick(mc, 0.28)).each(16, mc -> strapTick(mc, 0));
            filmEnd(s, "strap-run-" + n, 130);
        }
    }

    /** From behind, on the tool's side. */
    private static void strapTick(Minecraft mc, double target) {
        actorStep(mc, target);
        look(ax - 4.0, gy + 2.7, az + 4.0, ax + 0.1, gy + 1.95, az);
        apply(mc);
    }

    /** Bags held (seen by others and by yourself), dropped and in an item frame. */
    private static void hold(Script s) {
        for (int t = 0; t < 3; t++) {
            int i = t;
            String n = TIERS[t].name().toLowerCase();
            s.server(srv -> {
                if (i == 0) settleGround(srv);
                clean(srv, null);
                Scenarios.command(srv, "time set 9000");
                Scenarios.command(srv, "gamemode creative @p");
                ItemStack bag = bag(TIERS[i], i == 1 ? DyeColor.RED : null, i > 0);
                if (i == 2) Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
                Scenarios.sp(srv).setItemInHand(InteractionHand.MAIN_HAND, bag);
            }).waitTicks(20).run(mc -> {
                closeUp(mc);
                actorStart(mc, 0, 0);
                actor.setItemInHand(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().copy());
            }).waitTicks(i == 0 ? 80 : 4).each(10, mc -> actorStep(mc, 0));
            worn(s, "hold-" + n + "-front", -2.0, 1.6, 4.0);
            worn(s, "hold-" + n + "-side", -4.2, 1.5, 0.6);
            s.run(mc -> {
                mc.setCameraEntity(mc.player);
                mc.player.setYRot(180);
                mc.player.setXRot(8);
                actor.setPos(ax, ay - 30, az); actor.goal = actor.position();
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            }).waitTicks(20).capture("hold-" + n + "-self", 1).waitTicks(4).run(mc -> {
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
        }
        s.server(srv -> {
            ServerLevel level = srv.overworld();
            clean(srv, null);
            Scenarios.command(srv, "gamemode spectator @p");
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
            Scenarios.command(srv, "fill " + (gx - 2) + " " + (gy + 1) + " " + (gz - 2) + " " + (gx + 2) + " " + (gy + 3) + " " + (gz - 2) + " oak_planks");
            for (int i = 0; i < 3; i++) {
                ItemStack bag = bag(TIERS[i], i == 1 ? DyeColor.RED : null, i == 2);
                ItemEntity item = new ItemEntity(level, gx - 0.7 + i * 1.2, gy + 1, gz + 0.8, bag, 0, 0, 0);
                item.setNeverPickUp();
                level.addFreshEntity(item);
                var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, new BlockPos(gx - 1 + i, gy + 2, gz - 1), Direction.SOUTH);
                frame.setItem(bag.copy());
                level.addFreshEntity(frame);
            }
        }).run(mc -> { actor.setPos(ax, ay - 30, az); actor.goal = actor.position(); cam = null; closeUp(mc); }).waitTicks(40);
        still(s, "hold-dropped", 0.6, 1.8, 4.6, 0.8);
    }

    private static final net.minecraft.world.entity.decoration.ArmorStand[] STANDS = new net.minecraft.world.entity.decoration.ArmorStand[4];

    /** Bags on armour stands: bare, in armour, small; put on, taken, swapped and dropped through the stand's own click. */
    private static void stands(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            ServerLevel level = srv.overworld();
            Scenarios.command(srv, "time set 9000");
            for (int i = 0; i < 4; i++) {
                var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, gx - 2.5 + i * 2, gy + 1, gz + 0.5);
                stand.snapTo(gx - 2.5 + i * 2, gy + 1, gz + 0.5, 180, 0);
                level.addFreshEntity(stand);
                STANDS[i] = stand;
            }
            STANDS[1].setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            STANDS[1].setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            Scenarios.command(srv, "data merge entity " + STANDS[3].getStringUUID() + " {Small:1b}");
            ServerPlayer p = Scenarios.sp(srv);
            Scenarios.command(srv, "gamemode creative @p");
            Vec3 front = new Vec3(0, 1.2, -0.25), rear = new Vec3(0, 1.2, 0.25);
            for (int i = 0; i < 4; i++) {
                ItemStack bag = bag(TIERS[i % 3], i == 1 ? DyeColor.RED : i == 3 ? DyeColor.LIGHT_BLUE : null, i != 3);
                if (i == 0) Bags.TOOL.set(bag, List.of(new ItemStack(Items.IRON_PICKAXE)));
                p.setItemInHand(InteractionHand.MAIN_HAND, bag);
                p.interactOn(STANDS[i], InteractionHand.MAIN_HAND, front);
                SelfTest.record("stand " + i + " takes the held bag, creative too", Bags.worn(STANDS[i]) == bag && p.getMainHandItem().isEmpty(), p.getMainHandItem().toString());
            }
            Scenarios.command(srv, "gamemode survival @p");
            var armoured = STANDS[1];
            ItemStack bag = Bags.worn(armoured);
            p.interactOn(armoured, InteractionHand.MAIN_HAND, front);
            SelfTest.record("from the front you take the chestplate", p.getMainHandItem().is(Items.IRON_CHESTPLATE) && Bags.worn(armoured) == bag, p.getMainHandItem().toString());
            p.interactOn(armoured, InteractionHand.MAIN_HAND, front);
            p.interactOn(armoured, InteractionHand.MAIN_HAND, rear);
            SelfTest.record("from behind you take the bag", p.getMainHandItem() == bag && Bags.worn(armoured).isEmpty(), p.getMainHandItem().toString());
            p.interactOn(armoured, InteractionHand.MAIN_HAND, rear);
            p.setShiftKeyDown(true);
            p.interactOn(armoured, InteractionHand.MAIN_HAND, front);
            SelfTest.record("sneaking puts it on your back", Bags.worn(p) == bag && Bags.worn(armoured).isEmpty(), "");
            p.interactOn(armoured, InteractionHand.MAIN_HAND, front);
            SelfTest.record("sneaking again hangs it back", Bags.worn(p).isEmpty() && Bags.worn(armoured) == bag, "");
            p.setShiftKeyDown(false);
            Scenarios.command(srv, "gamemode spectator @p");
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
        }).run(PageFilm::closeUp).waitTicks(100);
        still(s, "stand-back", 1.0, 2.6, 7.2, 0.9);
        still(s, "stand-side", -5.0, 2.2, 5.0, 0.9);
        still(s, "stand-front", 3.4, 2.4, -6.4, 0.9);
        s.server(srv -> Scenarios.command(srv, "time set 18000")).waitTicks(40);
        still(s, "stand-night", 1.0, 2.6, 7.2, 0.9);
        s.server(srv -> Scenarios.command(srv, "kill " + STANDS[2].getStringUUID())).waitTicks(10).server(srv -> {
            var dropped = srv.overworld().getEntitiesOfClass(ItemEntity.class, STANDS[2].getBoundingBox().inflate(3), e -> Bags.isBag(e.getItem()));
            SelfTest.record("a stand that is gone leaves one bag", dropped.size() == 1, dropped.size() + "");
        });
    }

    /** The bags set down, opened and shut, filmed close. */
    private static void moves(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 9000");
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
        }).run(mc -> {
            closeUp(mc);
            look(gx + 3.4, gy + 2.6, gz + 4.2, gx + 0.5, gy + 1.5, gz + 0.5);
            snap(mc);
        }).waitTicks(100);
        film(s, "moves", 420);
        for (int t = 0; t < 3; t++) {
            int i = t;
            s.server(srv -> Scenarios.command(srv, "setblock " + (gx - 1 + i) + " " + (gy + 1) + " " + gz + " air"))
                .server(srv -> stand(srv, gx - 1 + i, TIERS[i], null, true, false)).waitTicks(8);
        }
        s.waitTicks(28).server(srv -> open(srv, true)).waitTicks(40).server(srv -> open(srv, false)).waitTicks(32);
        filmEnd(s, "moves", 420);
    }

    private static final net.minecraft.world.entity.animal.feline.Cat[] CATS = new net.minecraft.world.entity.animal.feline.Cat[3];

    /** Tame cats that find a set-down bag by themselves and sleep on it until it is opened; parrots on a worn one. */
    private static void pets(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 9000");
            ServerLevel level = srv.overworld();
            for (int t = 0; t < 3; t++) {
                stand(srv, gx - 3 + t * 3, TIERS[t], null, true, false);
                var cat = EntityTypes.CAT.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                cat.snapTo(gx - 3 + t * 3 + 0.5, gy + 1, gz + 2.5, 180, 0);
                cat.tame(Scenarios.sp(srv));
                cat.setOrderedToSit(false);
                level.addFreshEntity(cat);
                CATS[t] = cat;
            }
            Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 9) + " " + (gz + 9) + " 180 0");
        }).run(mc -> {
            closeUp(mc);
            look(gx + 2.5, gy + 3.2, gz + 7.5, gx + 0.5, gy + 1.6, gz + 0.5);
            snap(mc);
        }).waitTicks(60);
        for (int k = 0; k < 8; k++) {
            int n = k;
            s.waitTicks(80).run(mc -> {
                StringBuilder at = new StringBuilder();
                for (int t = 0; t < 3; t++) at.append(String.format("%.2f %.2f %.2f lying=%s path=%s sit=%s; ", CATS[t].getX() - (gx - 3 + t * 3) - 0.5, CATS[t].getY() - gy - 1,
                    CATS[t].getZ() - gz - 0.5, CATS[t].isLying(), CATS[t].getNavigation().getPath(), CATS[t].isOrderedToSit()));
                SelfTest.record("cats " + n, true, at.toString());
            });
        }
        s.check("a cat asleep on every bag", mc -> java.util.Arrays.stream(CATS).allMatch(c -> c.isLying() && c.getY() > gy + 1.5) ? null : "no");
        still(s, "pets-front", 0.3, 1.7, 3.6, 0.8);
        still(s, "pets-top", 0.2, 3.6, 2.2, 0.8);
        still(s, "pets-near", -2.2, 1.6, 2.6, 0.7);
        film(s, "pets-open", 150);
        s.waitTicks(10).server(srv -> { for (int t = 0; t < 3; t++) {
            BlockPos at = new BlockPos(gx - 3 + t * 3, gy + 1, gz);
            srv.overworld().setBlockAndUpdate(at, srv.overworld().getBlockState(at).setValue(io.github.profetgit.profetsbackpack.bag.BagBlock.OPEN, true));
        } }).waitTicks(40);
        filmEnd(s, "pets-open", 150);
        s.check("an opened bag wakes its cat", mc -> java.util.Arrays.stream(CATS).noneMatch(net.minecraft.world.entity.animal.feline.Cat::isLying) ? null : "still asleep");
        s.server(srv -> {
            for (int t = 0; t < 3; t++) {
                CATS[t].discard();
                Scenarios.command(srv, "setblock " + (gx - 3 + t * 3) + " " + (gy + 1) + " " + gz + " air");
            }
        });
        for (int t = 0; t < 3; t++) {
            Tier tier = TIERS[t];
            String n = tier.name().toLowerCase();
            s.server(srv -> {
                clean(srv, bag(tier, null, true));
                Scenarios.command(srv, "gamemode creative @p");
            }).run(mc -> {
                actorStart(mc, 0, 0);
                actor.setShoulderParrotLeft(java.util.Optional.of(net.minecraft.world.entity.animal.parrot.Parrot.Variant.RED_BLUE));
                actor.setShoulderParrotRight(tier == Tier.LEATHER ? java.util.Optional.empty()
                    : java.util.Optional.of(net.minecraft.world.entity.animal.parrot.Parrot.Variant.YELLOW_BLUE));
            }).waitTicks(4).each(16, mc -> actorStep(mc, 0));
            worn(s, "pets-parrot-" + n + "-back", 1.6, 2.6, -3.6);
            worn(s, "pets-parrot-" + n + "-side", 3.9, 1.9, -0.7);
            worn(s, "pets-parrot-" + n + "-front", -1.6, 2.0, 3.6);
        }
        s.run(mc -> asneak = true).each(12, mc -> actorStep(mc, 0));
        worn(s, "pets-parrot-sneak", 3.9, 1.9, -0.7);
        s.run(mc -> asneak = false).server(srv -> {
            ServerPlayer p = Scenarios.sp(srv);
            Scenarios.command(srv, "gamemode survival @p");
            p.setOnGround(true);
            var bird = EntityTypes.PARROT.create(srv.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            bird.snapTo(p.getX(), p.getY(), p.getZ(), 0, 0);
            bird.tame(p);
            srv.overworld().addFreshEntity(bird);
            boolean on = bird.setEntityOnShoulder(p);
            SelfTest.record("parrot gets on", on, "" + on);
        }).waitTicks(40).server(srv -> {
            ServerPlayer p = Scenarios.sp(srv);
            boolean before = p.getShoulderParrotLeft().isPresent();
            p.fallDistance = 1.5;
            p.handleShoulderEntities();
            boolean jump = p.getShoulderParrotLeft().isPresent();
            p.fallDistance = 4;
            p.handleShoulderEntities();
            boolean fall = p.getShoulderParrotLeft().isPresent();
            p.fallDistance = 0;
            SelfTest.record("parrot stays through a jump, leaves in a long fall", before && jump && !fall, before + " " + jump + " " + fall);
        });
    }

    /** Filled bags opened and shut: what is inside pokes out. */
    private static void poke(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 9000");
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
            net.minecraft.world.item.Item[][] things = {
                {Items.BREAD, Items.MAP, Items.TORCH},
                {Items.DIAMOND, Items.DIAMOND, Items.OAK_LOG, Items.APPLE, Items.IRON_PICKAXE},
                {Items.GOLDEN_CARROT, Items.CRAFTING_TABLE, Items.DIAMOND_SWORD, Items.ENDER_PEARL, Items.BOOK, Items.DIRT}};
            for (int t = 0; t < 3; t++) {
                stand(srv, gx - 1 + t, TIERS[t], null, false, false);
                BlockPos at = new BlockPos(gx - 1 + t, gy + 1, gz);
                var bag = (io.github.profetgit.profetsbackpack.bag.BagBlockEntity) srv.overworld().getBlockEntity(at);
                for (int i = 0; i < things[t].length; i++) bag.setItem(i, new ItemStack(things[t][i], 1));
            }
        }).run(mc -> {
            closeUp(mc);
            look(gx + 1.9, gy + 3.2, gz + 4.6, gx + 0.5, gy + 1.5, gz + 0.5);
            snap(mc);
        }).waitTicks(100);
        film(s, "poke", 240);
        s.waitTicks(10).server(srv -> open(srv, true)).waitTicks(40).server(srv -> open(srv, false)).waitTicks(30);
        filmEnd(s, "poke", 240);
        s.server(srv -> open(srv, true)).waitTicks(40);
        still(s, "poke-front", 0, 1.9, 3.8, 0.45);
        still(s, "poke-side", 2.8, 1.5, 3.0, 0.45);
        still(s, "poke-back", -2.2, 1.9, -3.4, 0.45);
        still(s, "poke-top", 0, 3.8, 1.8, 0.45);
    }

    // ------------------------------------------------------------ bed (page clip): stand by the bag, the bedroll rolls out, sleep, up again

    private static void bed(Script s) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set " + (TIME > 0 ? TIME : 11600));
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
            stand(srv, gx, Tier.NETHERITE, null, true, false);
            BlockPos at = new BlockPos(gx, gy + 1, gz);
            srv.overworld().setBlockAndUpdate(at, srv.overworld().getBlockState(at).setValue(io.github.profetgit.profetsbackpack.bag.BagBlock.LIGHT, 15));
        }).waitTicks(60).run(mc -> {
            bedside(mc);
            look(gx + 3.5, gy + 2.75, gz + 3.5, gx + 0.2, gy + 1.75, gz + 0.95);
            snap(mc);
        }).waitTicks(140);
        film(s, "bed", 330);
        s.each(14, PageFilm::stay)
            .server(srv -> napBag(srv).showMat(net.minecraft.core.Direction.SOUTH, true)).each(13, PageFilm::stay)
            .server(srv -> occupied(srv, true)).run(PageFilm::sleep).each(52, PageFilm::apply)
            .run(mc -> actor.clearSleepingPos()).run(PageFilm::bedside)
            .server(srv -> {
                occupied(srv, false);
                napBag(srv).showMat(net.minecraft.core.Direction.SOUTH, false);
            }).each(34, PageFilm::stay);
        filmEnd(s, "bed", 330);
    }

    private static void bedside(Minecraft mc) {
        actorStart(mc, -75, 25);
        ax = gx - 0.75;
        az = gz + 1.1;
        pushActor(mc);
        actor.setPos(ax, ay, az);
        actor.setOldPosAndRot();
    }

    private static void stay(Minecraft mc) {
        pushActor(mc);
        apply(mc);
    }

    /** The bedroll: out, someone in it, up again. */
    private static void nap(Script s, Tier tier) {
        s.server(srv -> {
            settleGround(srv);
            clean(srv, null);
            Scenarios.command(srv, "time set 9000");
            Scenarios.command(srv, "tp @p " + (gx + 8) + " " + (gy + 12) + " " + (gz + 30) + " 180 0");
            stand(srv, gx, tier, null, true, false);
        }).run(mc -> {
            closeUp(mc);
            look(gx + 5.2, gy + 3.6, gz + 4.6, gx + 0.5, gy + 1.3, gz + 1.7);
            snap(mc);
        }).waitTicks(100);
        film(s, "nap", 300);
        s.waitTicks(10).server(srv -> napBag(srv).showMat(net.minecraft.core.Direction.SOUTH, true)).waitTicks(13).server(srv -> occupied(srv, true)).run(PageFilm::sleep)
            .waitTicks(50).run(mc -> actor.discard()).server(srv -> {
                occupied(srv, false);
                napBag(srv).showMat(net.minecraft.core.Direction.SOUTH, false);
            });
        filmEnd(s, "nap", 300);
        s.server(srv -> napBag(srv).showMat(net.minecraft.core.Direction.SOUTH, true)).waitTicks(8);
        s.capture("nap-half", 1).waitTicks(20);
        still(s, "nap-empty", 3.6, 2.4, 3.6, 0.2);
        s.server(srv -> occupied(srv, true)).run(PageFilm::sleep).waitTicks(20);
        still(s, "nap-side", 5.5, 0.9, 1.3, 0.2);
        still(s, "nap-top", 0.6, 5.0, 1.8, 0.2);
        still(s, "nap-foot", 1.2, 1.9, 5.6, 0.2);
        still(s, "nap-head", -2.6, 2.2, -1.6, 0.2);
        still(s, "nap-close", 2.2, 1.3, 2.0, 0.2);
    }

    private static io.github.profetgit.profetsbackpack.bag.BagBlockEntity napBag(MinecraftServer srv) {
        return (io.github.profetgit.profetsbackpack.bag.BagBlockEntity) srv.overworld().getBlockEntity(new BlockPos(gx, gy + 1, gz));
    }

    private static void occupied(MinecraftServer srv, boolean yes) {
        BlockPos at = new BlockPos(gx, gy + 1, gz);
        srv.overworld().setBlockAndUpdate(at, srv.overworld().getBlockState(at).setValue(io.github.profetgit.profetsbackpack.bag.BagBlock.OCCUPIED, yes));
    }

    private static void sleep(Minecraft mc) {
        BlockPos at = new BlockPos(gx, gy + 1, gz);
        actorStart(mc, 0, 0);
        var spot = ((io.github.profetgit.profetsbackpack.bag.BagBlockEntity) mc.level.getBlockEntity(at)).sleepSpot();
        actor.setSleepingPos(at);
        actor.setPose(Pose.SLEEPING);
        actor.setPos(spot);
        actor.goal = spot;
        actor.setOldPosAndRot();
    }

    private static void open(MinecraftServer srv, boolean open) {
        for (int t = 0; t < 3; t++) {
            BlockPos at = new BlockPos(gx - 1 + t, gy + 1, gz);
            srv.overworld().setBlockAndUpdate(at, srv.overworld().getBlockState(at)
                .setValue(io.github.profetgit.profetsbackpack.bag.BagBlock.OPEN, open));
        }
    }

    /** Every tier on a running back: start, run past, stop, seen close from behind and the side; armour on the last. */
    private static void run(Script s) {
        for (int t = 0; t < 3; t++) {
            Tier tier = TIERS[t];
            String n = "run-" + tier.name().toLowerCase();
            s.server(srv -> {
                settleGround(srv);
                clean(srv, bag(tier, null, true));
                Scenarios.command(srv, "time set 9000");
                Scenarios.command(srv, "tp @p " + (gx + 0.5) + " " + (gy + 1) + " " + (gz + 0.5) + " -90 0");
            }).waitTicks(20).run(mc -> {
                closeUp(mc);
                mc.options.fov().set(40);
                actorStart(mc, -90, 0);
                if (tier == Tier.NETHERITE) actor.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                runLook(mc);
                snap(mc);
            }).each(50, mc -> runTick(mc, 0));
            film(s, n, 200);
            s.each(4, mc -> runTick(mc, 0)).each(34, mc -> runTick(mc, 0.28)).each(32, mc -> runTick(mc, 0));
            filmEnd(s, n, 200);
        }
    }

    private static void runTick(Minecraft mc, double target) {
        actorStep(mc, target);
        runLook(mc);
        apply(mc);
    }

    private static void runLook(Minecraft mc) {
        look(ax - 2.6, gy + 2.7, az - 2.4, ax + 0.1, gy + 1.95, az);
    }
}
