package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Every message between game and server. The loader entries register them and call the handlers on the game's own thread. */
public final class Messages {
    public record ToServer<T extends CustomPacketPayload>(Class<T> kind, CustomPacketPayload.Type<T> type,
                                                          StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler) {}

    public record ToClient<T extends CustomPacketPayload>(Class<T> kind, CustomPacketPayload.Type<T> type,
                                                          StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Consumer<T> handler) {}

    /** Set by the client. */
    public static Consumer<BackPayload> onBack = payload -> {};
//? if >=26.1 {
    public static Consumer<BagMovePayload> onMove = payload -> {};
//?}

    public static final List<ToServer<?>> TO_SERVER = List.of(
        new ToServer<>(BagKeyPayload.class, BagKeyPayload.TYPE, BagKeyPayload.CODEC, (player, m) -> Carry.key(player, m.setDown())),
        new ToServer<>(MagnetPayload.class, MagnetPayload.TYPE, MagnetPayload.CODEC, (player, m) -> {
            if (player.containerMenu instanceof BagMenu menu) menu.toggleMagnet();
        }),
        new ToServer<>(LightModePayload.class, LightModePayload.TYPE, LightModePayload.CODEC, (player, m) -> WornLight.mode(player, m.blocks())),
        new ToServer<>(FilterPayload.class, FilterPayload.TYPE, FilterPayload.CODEC, (player, m) -> {
            if (player.containerMenu instanceof BagMenu menu) menu.setFilter(m.magnet(), m.index());
        }),
        new ToServer<>(SwapToolPayload.class, SwapToolPayload.TYPE, SwapToolPayload.CODEC, (player, m) -> Carry.swapTool(player)));

    public static final List<ToClient<?>> TO_CLIENT = List.of(
        new ToClient<>(SettingsPayload.class, SettingsPayload.TYPE, SettingsPayload.CODEC, m -> Config.use(m.settings())),
//? if >=26.1 {
        new ToClient<>(BagMovePayload.class, BagMovePayload.TYPE, BagMovePayload.CODEC, m -> onMove.accept(m)),
//?}
        new ToClient<>(BackPayload.class, BackPayload.TYPE, BackPayload.CODEC, m -> onBack.accept(m)));

    private Messages() {}

//? if <1.21 {
/*    /^* The bytes of a message, for the old way of sending. ^/
    public static net.minecraft.network.FriendlyByteBuf write(CustomPacketPayload payload) {
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        for (ToServer<?> m : TO_SERVER) if (m.kind() == payload.getClass()) put(m.codec(), buf, payload);
        for (ToClient<?> m : TO_CLIENT) if (m.kind() == payload.getClass()) put(m.codec(), buf, payload);
        return buf;
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> void put(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, net.minecraft.network.FriendlyByteBuf buf, CustomPacketPayload payload) {
        codec.encode(buf, (T) payload);
    }
*///?}
}
