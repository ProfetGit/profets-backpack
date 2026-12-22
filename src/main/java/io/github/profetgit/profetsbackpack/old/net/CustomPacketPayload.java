package io.github.profetgit.profetsbackpack.old.net;

import net.minecraft.resources.ResourceLocation;

/** 1.20.1 has no payload types yet: the same shape as the later ones, so the messages are written once. */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {}
}
