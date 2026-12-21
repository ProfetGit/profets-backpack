package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The bag button on the inventory screen was clicked: {@link #CLICK} or {@link #SHIFT_CLICK}. */
public record BagButtonPayload(int action) implements CustomPacketPayload {
    public static final int CLICK = 0, SHIFT_CLICK = 1;
    public static final Type<BagButtonPayload> TYPE = new Type<>(ProfetsBackpack.id("button"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BagButtonPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, BagButtonPayload::action, BagButtonPayload::new);

    @Override
    public Type<BagButtonPayload> type() {
        return TYPE;
    }
}
