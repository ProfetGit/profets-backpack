package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BagKeyPayload(boolean setDown) implements CustomPacketPayload {
    public static final Type<BagKeyPayload> TYPE = new Type<>(ProfetsBackpack.id("key"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BagKeyPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.BOOL, BagKeyPayload::setDown, BagKeyPayload::new);

    @Override
    public Type<BagKeyPayload> type() {
        return TYPE;
    }
}
