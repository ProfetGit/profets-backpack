package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The magnet switch on the bag screen was pressed. */
public record MagnetPayload() implements CustomPacketPayload {
    public static final Type<MagnetPayload> TYPE = new Type<>(ProfetsBackpack.id("magnet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MagnetPayload> CODEC = StreamCodec.unit(new MagnetPayload());

    @Override
    public Type<MagnetPayload> type() {
        return TYPE;
    }
}
