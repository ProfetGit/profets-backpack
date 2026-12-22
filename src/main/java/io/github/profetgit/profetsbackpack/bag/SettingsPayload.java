package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The pack's settings, from the server to a player who joins. */
public record SettingsPayload(Config.Shared settings) implements CustomPacketPayload {
    public static final Type<SettingsPayload> TYPE = new Type<>(ProfetsBackpack.id("settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsPayload> CODEC = StreamCodec.composite(
        Config.Shared.CODEC, SettingsPayload::settings, SettingsPayload::new);

    @Override
    public Type<SettingsPayload> type() {
        return TYPE;
    }
}
