package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The key that changes the held tool with the strapped one. */
public record SwapToolPayload() implements CustomPacketPayload {
    public static final Type<SwapToolPayload> TYPE = new Type<>(ProfetsBackpack.id("swap_tool"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SwapToolPayload> CODEC = StreamCodec.unit(new SwapToolPayload());

    @Override
    public Type<SwapToolPayload> type() {
        return TYPE;
    }
}
