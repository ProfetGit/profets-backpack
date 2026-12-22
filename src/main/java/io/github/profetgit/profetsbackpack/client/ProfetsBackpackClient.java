package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import io.github.profetgit.profetsbackpack.bag.BagKeyPayload;
import io.github.profetgit.profetsbackpack.bag.SettingsPayload;
import io.github.profetgit.profetsbackpack.bag.SwapToolPayload;
import io.github.profetgit.profetsbackpack.Config;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entry. */
public final class ProfetsBackpackClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Profet's Backpack");
    public static KeyMapping open, swapTool;

    @Override
    public void onInitializeClient() {
        LanternLight.register();
        KeyMapping.Category category = KeyMapping.Category.register(ProfetsBackpack.id("keys"));
        // Traveler's Lantern already sits on B
        int key = FabricLoader.getInstance().isModLoaded("travelers_lantern") ? InputConstants.KEY_0 : InputConstants.KEY_B;
        open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.profets_backpack.open", key, category));
        swapTool = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.profets_backpack.swap_tool", InputConstants.KEY_V, category));
        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.TYPE, (payload, context) -> Config.use(payload.settings()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Config.load());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (swapTool.consumeClick()) {
                if (mc.player != null && !Bags.worn(mc.player).isEmpty()) ClientPlayNetworking.send(new SwapToolPayload());
            }
            while (open.consumeClick()) {
                if (mc.player != null && !Bags.worn(mc.player).isEmpty()) {
                    ClientPlayNetworking.send(new BagKeyPayload(mc.player.isShiftKeyDown()));
                }
            }
        });
        BlockEntityRendererProvider<BagBlockEntity, BagBlockRenderer.State> placed = context -> new BagBlockRenderer();
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
            ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, ProfetsBackpack.id("leather_backpack")),
            placed);
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, ProfetsBackpack.id("backpack"), BagItemRenderer.Unbaked.CODEC);
        net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<io.github.profetgit.profetsbackpack.bag.BagMenu, BagScreen> screen = BagScreen::new;
        Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
            ResourceKey.create(ClientRegistries.MENU_SCREEN, ProfetsBackpack.id("bag")), screen);
        BagItem.openWorn = () -> ClientPlayNetworking.send(new BagKeyPayload(false));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || stack.isEmpty() || stack != Bags.worn(mc.player)) return;
            // the worn bag says how to open it instead of how to wear it
            lines.replaceAll(line -> line.getContents() instanceof TranslatableContents text && text.getKey().equals("tooltip.profets_backpack.bag")
                ? Component.translatable("tooltip.profets_backpack.bag_worn").withStyle(ChatFormatting.GRAY) : line);
        });
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new BagLayer(avatar, context.getModelSet()));
            if (renderer instanceof ArmorStandRenderer stand) helper.register(new StandBagLayer(stand));
        });
    }
}
