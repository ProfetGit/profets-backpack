package io.github.profetgit.profetsbackpack.platform.neoforge;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.Bags;
//? if >=26.1 {
import io.github.profetgit.profetsbackpack.client.BagBlockRenderer;
import io.github.profetgit.profetsbackpack.client.BagItemRenderer;
//?}
import io.github.profetgit.profetsbackpack.client.BagScreen;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

final class NeoForgeClient {
    private NeoForgeClient() {}

    static void register(IEventBus modBus) {
        ProfetsBackpackClient.init();
        modBus.addListener((RegisterKeyMappingsEvent e) -> ProfetsBackpackClient.keys().forEach(e::register));
//? if >=26.4 {
        modBus.addListener((net.neoforged.neoforge.registries.RegisterEvent e) -> {
            e.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, ProfetsBackpack.id("leather_backpack"), BagBlockRenderer::provider);
            e.register(net.minecraft.client.core.registries.ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, ProfetsBackpack.id("backpack"), () -> BagItemRenderer.Unbaked.CODEC);
            e.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, ProfetsBackpack.id("bag"), BagScreen::constructor);
        });
//?} else if >=26.1 {
/*        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Bags.BLOCK_ENTITY, context -> new BagBlockRenderer()));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> e.register(Bags.MENU, BagScreen::new));
*///?} else {
/*        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Bags.BLOCK_ENTITY,
            context -> new io.github.profetgit.profetsbackpack.old.client.OldBagBlockRenderer()));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> e.register(Bags.MENU, BagScreen::new));
*///?}
//? if >=1.21.4 <26.4 {
/*        modBus.addListener((net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent e) ->
            e.register(ProfetsBackpack.id("backpack"), BagItemRenderer.Unbaked.CODEC));
*///?}
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ProfetsBackpackClient.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> ProfetsBackpackClient.joined());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ProfetsBackpackClient.disconnected());
    }

    static void send(CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(payload)) return;
//? if >=1.21.9 {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
//?} else {
/*        net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
*///?}
    }
}
