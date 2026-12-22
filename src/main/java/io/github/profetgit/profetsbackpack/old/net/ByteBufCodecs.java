package io.github.profetgit.profetsbackpack.old.net;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

public final class ByteBufCodecs {
    public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of((buf, v) -> new FriendlyByteBuf(buf).writeVarInt(v), buf -> new FriendlyByteBuf(buf).readVarInt());
    public static final StreamCodec<ByteBuf, String> STRING_UTF8 = StreamCodec.of((buf, v) -> new FriendlyByteBuf(buf).writeUtf(v), buf -> new FriendlyByteBuf(buf).readUtf());

    private ByteBufCodecs() {}

    public static <B extends ByteBuf, V> Function<StreamCodec<B, V>, StreamCodec<B, List<V>>> list() {
        return each -> StreamCodec.of((buf, all) -> {
            new FriendlyByteBuf(buf).writeVarInt(all.size());
            for (V v : all) each.encode(buf, v);
        }, buf -> {
            int n = new FriendlyByteBuf(buf).readVarInt();
            List<V> all = new ArrayList<>();
            for (int i = 0; i < n; i++) all.add(each.decode(buf));
            return all;
        });
    }
}
