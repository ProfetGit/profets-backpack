package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Comp;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Leaving a world with a bag on and coming back: the player is let in, and the bag is where it was on both sides. */
final class RejoinScene {
    private RejoinScene() {}

    private static String world, onServer;

    static void rejoin(Script s) {
        s.server(server -> {
                ItemStack bag = new ItemStack(Bags.item(Tier.IRON));
                Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.APPLE, 3)));
                Bags.put(player(server), bag);
                world = server.getWorldData().getLevelName();
            })
            .waitTicks(20)
            .check("before leaving: the client sees the bag", mc -> kept(mc, 5))
            .run(TestCompat::leaveWorld)
            .until("the world to close", 2400, mc -> mc.level == null && mc.getSingleplayerServer() == null)
            .waitTicks(20)
            .run(mc -> TestCompat.openWorld(mc, world))
            .until("the world to open again", 2400, mc -> {
                TestCompat.skipBackup(mc);
                return mc.gui.screen() instanceof DisconnectedScreen || mc.player != null && mc.level != null && mc.gui.screen() == null;
            })
            .check("let into the world again", mc -> mc.gui.screen() instanceof DisconnectedScreen screen ? screen.getNarrationMessage().getString() : null)
            .waitTicks(40);
        look(s, "after rejoining, server", 5);
        s.check("after rejoining: the client sees the bag", mc -> kept(mc, 5))
            .server(server -> {
                ItemStack bag = Bags.worn(player(server));
                Bags.CONTENTS.set(bag, List.of(new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.APPLE, 3)));
                Bags.resync(player(server), bag);
            })
            .waitTicks(20)
            .check("a change inside the worn bag reaches the client", mc -> kept(mc, 2));
    }

    private static void look(Script s, String name, int diamonds) {
        s.server(server -> onServer = describe(Bags.worn(player(server))))
            .check(name + ": the bag and its contents", mc -> onServer.equals(want(diamonds)) ? null : onServer);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static String kept(Minecraft mc, int diamonds) {
        String got = describe(Bags.worn(mc.player));
        return got.equals(want(diamonds)) ? null : got;
    }

    private static String want(int diamonds) {
        return "iron=true diamonds=" + diamonds + " apples=3";
    }

    private static String describe(ItemStack bag) {
        int diamonds = 0, apples = 0;
        if (Bags.isBag(bag)) for (ItemStack item : Comp.filled(Bags.CONTENTS, bag)) {
            if (item.is(Items.DIAMOND)) diamonds += item.getCount();
            if (item.is(Items.APPLE)) apples += item.getCount();
        }
        return "iron=" + bag.is(Bags.item(Tier.IRON)) + " diamonds=" + diamonds + " apples=" + apples;
    }
}
