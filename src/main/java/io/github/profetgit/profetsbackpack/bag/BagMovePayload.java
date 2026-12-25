package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Somebody set their bag down or took one up: a game that knows this shows it happening. */
public record BagMovePayload(int entity, boolean up, BlockPos pos, float yaw, ItemStack bag) implements CustomPacketPayload {
    public static final Type<BagMovePayload> TYPE = new Type<>(ProfetsBackpack.id("move"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BagMovePayload> CODEC = StreamCodec.of((buf, value) -> {
        buf.writeVarInt(value.entity);
        buf.writeBoolean(value.up);
        buf.writeBlockPos(value.pos);
        buf.writeFloat(value.yaw);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, value.bag);
    }, buf -> new BagMovePayload(buf.readVarInt(), buf.readBoolean(), buf.readBlockPos(), buf.readFloat(),
        ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));

    @Override
    public Type<BagMovePayload> type() {
        return TYPE;
    }
}
