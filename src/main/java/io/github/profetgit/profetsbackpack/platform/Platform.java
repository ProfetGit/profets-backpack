package io.github.profetgit.profetsbackpack.platform;

import io.github.profetgit.profetsbackpack.bag.BackStore;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.OtherSlot;
import java.nio.file.Path;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What the shared code needs from the mod loader; each entry class sets it before anything else. */
public interface Platform {
    String loader();

    Path configDir();

    boolean isModLoaded(String id);

    void toServer(CustomPacketPayload payload);

    /** Does nothing for a player whose game doesn't know the message. */
    void toPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Whether this player's game takes this message. */
    default boolean knows(ServerPlayer player, CustomPacketPayload payload) {
        return false;
    }

    /** The bag's menu; {@code opening} goes to the client before its screen is built. */
    MenuType<BagMenu> menuType();

    void openMenu(ServerPlayer player, MenuProvider menu, int opening);

    BlockEntityType<BagBlockEntity> blockEntityType(BiFunction<BlockPos, BlockState, BagBlockEntity> make, Block... blocks);

    /** Where a worn bag is kept. */
    BackStore back();

    /** Another mod's back slot that stands in for ours, or null. */
    default OtherSlot otherSlot() {
        return null;
    }

    static Platform get() {
        return Holder.current;
    }

    static void set(Platform platform) {
        Holder.current = platform;
    }

    final class Holder {
        private static volatile Platform current;

        private Holder() {}
    }
}
