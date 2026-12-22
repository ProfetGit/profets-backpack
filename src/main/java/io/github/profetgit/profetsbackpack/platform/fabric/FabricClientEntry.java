package io.github.profetgit.profetsbackpack.platform.fabric;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Messages;
//? if >=26.1 {
import io.github.profetgit.profetsbackpack.client.BagBlockRenderer;
import io.github.profetgit.profetsbackpack.client.BagItemRenderer;
//?}
import io.github.profetgit.profetsbackpack.client.BagScreen;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ProfetsBackpackClient.init();
        for (KeyMapping key : ProfetsBackpackClient.keys()) {
//? if >=26.1 {
            net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(key);
//?} else {
/*            net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(key);
*///?}
        }
        Messages.TO_CLIENT.forEach(FabricClientEntry::receive);
//? if >=26.4 {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ProfetsBackpack.id("leather_backpack"), BagBlockRenderer.provider());
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, ProfetsBackpack.id("backpack"), BagItemRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, ProfetsBackpack.id("bag"), BagScreen.constructor());
//?} else {
/*        net.minecraft.client.gui.screens.MenuScreens.register(Bags.MENU, BagScreen::new);
*///?}
//? if >=26.1 <26.4 {
/*        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Bags.BLOCK_ENTITY, context -> new BagBlockRenderer());
*///?} else if <26.1 {
/*        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Bags.BLOCK_ENTITY, context -> new io.github.profetgit.profetsbackpack.old.client.OldBagBlockRenderer());
*///?}
//? if >=1.21.4 <26.4 {
/*        io.github.profetgit.profetsbackpack.mixin.SpecialModelRenderersAccessor.profets_backpack$renderers().put(ProfetsBackpack.id("backpack"), BagItemRenderer.Unbaked.CODEC);
*///?}
        ClientTickEvents.END_CLIENT_TICK.register(ProfetsBackpackClient::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> ProfetsBackpackClient.joined());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> ProfetsBackpackClient.disconnected());
    }

    private static <T extends CustomPacketPayload> void receive(Messages.ToClient<T> m) {
//? if >=1.21 {
        ClientPlayNetworking.registerGlobalReceiver(m.type(), (payload, context) -> m.handler().accept(payload));
//?} else {
/*        ClientPlayNetworking.registerGlobalReceiver(m.type().id(), (mc, handler, buf, sender) -> {
            T payload = m.codec().decode(buf);
            mc.execute(() -> m.handler().accept(payload));
        });
*///?}
    }
}
