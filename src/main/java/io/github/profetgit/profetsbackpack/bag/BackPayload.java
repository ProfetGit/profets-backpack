package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** What someone has on their back, where the loader has no way of its own to tell ({@link OwnBackStore}). */
public record BackPayload(int entity, ItemStack bag) implements CustomPacketPayload {
    public static final Type<BackPayload> TYPE = new Type<>(ProfetsBackpack.id("back"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackPayload> CODEC = StreamCodec.of((buf, value) -> {
        buf.writeVarInt(value.entity);
//? if >=1.21 {
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, value.bag);
//?} else {
/*        buf.writeItem(value.bag);
*///?}
    }, buf -> new BackPayload(buf.readVarInt(),
//? if >=1.21 {
        ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));
//?} else {
/*        buf.readItem()));
*///?}

    @Override
    public Type<BackPayload> type() {
        return TYPE;
    }
}
