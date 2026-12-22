package io.github.profetgit.profetsbackpack.platform.forge;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.client.BagBlockRenderer;
import io.github.profetgit.profetsbackpack.client.BagItemRenderer;
import io.github.profetgit.profetsbackpack.client.BagScreen;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

final class ForgeClient {
    private ForgeClient() {}

    static void register(FMLJavaModLoadingContext context) {
        ProfetsBackpackClient.init();
        RegisterKeyMappingsEvent.BUS.addListener(e -> ProfetsBackpackClient.keys().forEach(e::register));
//? if >=26.4 {
        net.minecraftforge.registries.RegisterEvent.getBus(context.getModBusGroup()).addListener(e -> {
            e.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, ProfetsBackpack.id("leather_backpack"), BagBlockRenderer::provider);
            e.register(net.minecraft.client.core.registries.ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, ProfetsBackpack.id("backpack"), () -> BagItemRenderer.Unbaked.CODEC);
            e.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, ProfetsBackpack.id("bag"), BagScreen::constructor);
        });
//?} else {
/*        net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers.BUS.addListener(e ->
            e.registerBlockEntityRenderer(Bags.BLOCK_ENTITY, x -> new BagBlockRenderer()));
        io.github.profetgit.profetsbackpack.mixin.SpecialModelRenderersAccessor.profets_backpack$renderers().put(ProfetsBackpack.id("backpack"), BagItemRenderer.Unbaked.CODEC);
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(e -> {
            e.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(Bags.MENU, BagScreen::new));
        });
*///?}
        TickEvent.ClientTickEvent.Post.BUS.addListener(e -> ProfetsBackpackClient.tick(Minecraft.getInstance()));
        ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(e -> ProfetsBackpackClient.joined());
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(e -> ProfetsBackpackClient.disconnected());
    }

    static void send(SimpleChannel channel, CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && channel.isRemotePresent(connection.getConnection())) channel.send(payload, PacketDistributor.SERVER.noArg());
    }
}
