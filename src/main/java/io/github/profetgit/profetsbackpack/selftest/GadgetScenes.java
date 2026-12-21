package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.MagnetPayload;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;

/** Scenes for the gadget slots, the magnet and the refill. */
final class GadgetScenes {
    private GadgetScenes() {}

    private static String result = "";

    private static ItemStack bag(Tier tier, Item... gadgets) {
        ItemStack bag = new ItemStack(Bags.item(tier));
        List<ItemStack> list = new ArrayList<>();
        for (Item gadget : gadgets) list.add(new ItemStack(gadget));
        bag.set(Bags.GADGETS, ItemContainerContents.fromItems(list));
        return bag;
    }

    private static void clean(MinecraftServer server) {
        ServerLevel level = server.overworld();
        ServerPlayer p = Scenarios.sp(server);
        p.closeContainer();
        p.removeAttached(Bags.BACK);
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
            .run(mc -> ClientPlayNetworking.send(new MagnetPayload())).waitTicks(10)
            .check("magnet switch " + (expectOn ? "on" : "off") + " on the screen and on the stack", mc ->
                mc.player.containerMenu instanceof BagMenu menu && menu.magnetOn() == expectOn
                    && Gadgets.magnetOn(Bags.worn(mc.player)) == expectOn ? null : "screen/stack not " + expectOn)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
    }

    static void magnet(Script s) {
        s.server(server -> {
            clean(server);
            Scenarios.sp(server).setAttached(Bags.BACK, bag(Tier.NETHERITE, Gadgets.MAGNET));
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
                Scenarios.sp(server).setAttached(Bags.BACK, bag(Tier.NETHERITE, Gadgets.MAGNET));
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
                Scenarios.sp(server).setAttached(Bags.BACK, bag(Tier.NETHERITE, Gadgets.MAGNET, Gadgets.REFILL));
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
        p.setAttached(Bags.BACK, bag);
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
