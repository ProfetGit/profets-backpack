package io.github.profetgit.profetsbackpack.bag;

//? if >=26.1 {
import io.github.profetgit.profetsbackpack.platform.Platform;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Tells the games nearby that a worn bag is being set down or a set-down one taken up. The bag has already moved by then;
 * this is only for showing it. A game that shows it plays the sounds on its own beat, the others hear them from here.
 */
final class Moves {
    private Moves() {}

    /** {@code pos} is where the bag stands (or stood), {@code yaw} where its front looks. */
    static void show(Player mover, BlockPos pos, float yaw, ItemStack bag, boolean up) {
        ServerLevel level = (ServerLevel) mover.level();
//? if >=26.1 {
        BagMovePayload message = new BagMovePayload(mover.getId(), up, pos, yaw, bag.copy());
        for (ServerPlayer other : level.players()) {
            if (other.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64 * 64) continue;
            if (Platform.get().knows(other, message)) Platform.get().toPlayer(other, message);
            else if (other.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 16 * 16) {
                if (!up) hear(other, pos, net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WOOL.placeSound().orElseThrow().value()), SoundSource.BLOCKS, 0.7F);
                hear(other, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, up ? 1.0F : 0.8F);
            }
        }
//?} else {
/*        if (!up) level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 1.0F, 0.7F);
        Carry.sound(level, pos, up ? 1.0F : 0.8F);
*///?}
    }
//? if >=26.1 {

    private static void hear(ServerPlayer player, BlockPos pos, Holder<SoundEvent> sound, SoundSource source, float pitch) {
        player.connection.send(new ClientboundSoundPacket(sound, source, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F, pitch,
            player.getRandom().nextLong()));
    }
//?}
}
