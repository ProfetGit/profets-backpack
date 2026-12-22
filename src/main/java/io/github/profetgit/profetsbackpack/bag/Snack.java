package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.world.item.component.Consumable;
//?}

/**
 * The snack gadget on a worn bag: a hungry wearer eats from it. Only plain food, never something with an effect of its
 * own (golden apples, stews of suspicion, rotten flesh), and only what fills no more than is missing, unless too hungry to run.
 */
public final class Snack {
    private static final int INTERVAL = 20, FULL = 20;
    /** At this hunger and below a player can't sprint: then anything plain will do. */
    private static final int STARVED = 6;

    private Snack() {}

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator() || player.isUsingItem() || !player.canEat(false)) continue;
            ItemStack worn = Bags.worn(player);
            if (worn.isEmpty() || !Gadgets.has(worn, Gadgets.SNACK)) continue;
            // an open screen has its own copy of the slots: leave the bag alone while it is looked at
            if (player.containerMenu instanceof BagMenu menu && menu.bag() == worn) continue;
            eat(player, worn);
        }
    }

    private static void eat(ServerPlayer player, ItemStack worn) {
        int hunger = player.getFoodData().getFoodLevel();
        BagContainer bag = new BagContainer(((BagItem) worn.getItem()).tier(), worn, p -> true, () -> Bags.resync(player, worn));
        int best = -1, most = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) {
            int fills = plain(bag.getItem(i));
            if (fills <= most || hunger > STARVED && hunger + fills > FULL) continue;
            best = i;
            most = fills;
        }
        if (best < 0) return;
        ItemStack bite = bag.removeItem(best, 1);
//? if >=26.1 {
        Consumable how = bite.get(DataComponents.CONSUMABLE);
        ItemStack rest = bite.finishUsingItem(player.level(), player);
        // the game leaves the eater out: their own client normally makes the sound itself
//? if >=26.4 {
        var sound = how.sound().orElse(null);
//?} else {
/*        var sound = how.sound();
*///?}
        if (sound != null) player.connection.send(new ClientboundSoundEntityPacket(sound, SoundSource.PLAYERS, player, 0.6F, 1.0F, player.getRandom().nextLong()));
//?} else {
/*        // here the game itself makes the sound for everyone, the eater too
        ItemStack rest = bite.finishUsingItem(player.level(), player);
*///?}
        if (rest.isEmpty()) return;
        rest = bag.addItem(rest); // the bowl or bottle
        if (!rest.isEmpty() && !player.getInventory().add(rest)) player.drop(rest, false, Prediction.SERVER_ONLY);
    }

    /** How much hunger this fills, 0 for what the gadget leaves alone. */
    private static int plain(ItemStack stack) {
//? if >=26.1 {
        FoodProperties food = stack.get(DataComponents.FOOD);
        Consumable how = stack.get(DataComponents.CONSUMABLE);
        if (food == null || how == null || !how.onConsumeEffects().isEmpty() || stack.has(DataComponents.SUSPICIOUS_STEW_EFFECTS)) return 0;
        return food.nutrition();
//?} else if >=1.21 {
/*        FoodProperties food = stack.get(DataComponents.FOOD);
        return food == null || !food.effects().isEmpty() || stack.has(DataComponents.SUSPICIOUS_STEW_EFFECTS) || stack.is(net.minecraft.world.item.Items.CHORUS_FRUIT) ? 0 : food.nutrition();
*///?} else {
/*        FoodProperties food = stack.getItem().getFoodProperties();
        return food == null || !food.getEffects().isEmpty() || stack.is(net.minecraft.world.item.Items.SUSPICIOUS_STEW) || stack.is(net.minecraft.world.item.Items.CHORUS_FRUIT) ? 0 : food.getNutrition();
*///?}
    }
}
