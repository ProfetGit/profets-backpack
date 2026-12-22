package io.github.profetgit.profetsbackpack.platform.forge;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.client.BagScreen;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import io.github.profetgit.profetsbackpack.old.client.OldBagBlockRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

final class ForgeClient {
    private ForgeClient() {}

    static void register(IEventBus modBus) {
        ProfetsBackpackClient.init();
        modBus.addListener((RegisterKeyMappingsEvent e) -> ProfetsBackpackClient.keys().forEach(e::register));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Bags.BLOCK_ENTITY, context -> new OldBagBlockRenderer()));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> MenuScreens.register(Bags.MENU, BagScreen::new)));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post e) -> ProfetsBackpackClient.tick(Minecraft.getInstance()));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> ProfetsBackpackClient.joined());
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ProfetsBackpackClient.disconnected());
    }

    static void send(SimpleChannel channel, CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && channel.isRemotePresent(connection.getConnection())) channel.send(payload, PacketDistributor.SERVER.noArg());
    }
}
