package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Which worn lanterns this client can't light itself and wants light blocks for: {@link #OWN}, {@link #OTHERS}, both or none. */
public record LightModePayload(int blocks) implements CustomPacketPayload {
    public static final int OWN = 1, OTHERS = 2;
    public static final Type<LightModePayload> TYPE = new Type<>(ProfetsBackpack.id("light_mode"));
    public static final StreamCodec<ByteBuf, LightModePayload> CODEC = ByteBufCodecs.VAR_INT.map(LightModePayload::new, LightModePayload::blocks);

    @Override
    public Type<LightModePayload> type() {
        return TYPE;
    }
}
