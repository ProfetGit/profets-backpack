package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A place in the magnet's or the void gadget's list was clicked; the server knows what is on the cursor. */
public record FilterPayload(boolean magnet, int index) implements CustomPacketPayload {
    public static final Type<FilterPayload> TYPE = new Type<>(ProfetsBackpack.id("filter"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FilterPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, FilterPayload::magnet, ByteBufCodecs.VAR_INT, FilterPayload::index, FilterPayload::new);

    @Override
    public Type<FilterPayload> type() {
        return TYPE;
    }
}
