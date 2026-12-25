package io.github.profetgit.profetsbackpack.platform.fabric;

//? if fabric {
import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BackStore;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Life;
import io.github.profetgit.profetsbackpack.bag.Messages;
import io.github.profetgit.profetsbackpack.bag.OtherSlot;
import io.github.profetgit.profetsbackpack.bag.OwnBackStore;
import io.github.profetgit.profetsbackpack.platform.Platform;
import io.github.profetgit.profetsbackpack.platform.compat.TrinketSlot;
import java.nio.file.Path;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class FabricEntry implements ModInitializer, Platform {
    private final OtherSlot trinkets = trinkets();
//? if >=1.21 {
    private final BackStore back = new AttachedBack();
//?} else {
/*    private final BackStore back = new OwnBackStore();
*///?}

    @Override
    public void onInitialize() {
        Platform.set(this);
        Config.load();
        Bags.register(new Bags.Registrar() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> void add(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends T> thing) {
                Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getValue(registry.identifier()), ProfetsBackpack.id(name), thing.get());
            }
        });
        Bags.ready();
//? if >=26.1 {
        net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
//?} else {
/*        net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
*///?}
            .register(out -> Bags.creative().forEach(out::accept));
        Messages.TO_SERVER.forEach(FabricEntry::toServer);
        Messages.TO_CLIENT.forEach(FabricEntry::toClient);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> Life.starting());
        ServerTickEvents.END_SERVER_TICK.register(Life::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Life.joined(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Life.left(handler.player));
        ServerEntityEvents.ENTITY_LOAD.register(Life::loaded);
    }

    private static <T extends CustomPacketPayload> void toServer(Messages.ToServer<T> m) {
//? if >=26.1 {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(m.type(), m.codec());
//?} else if >=1.21 {
/*        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(m.type(), m.codec());
*///?}
//? if >=1.21 {
        ServerPlayNetworking.registerGlobalReceiver(m.type(), (payload, context) -> m.handler().accept(context.player(), payload));
//?} else {
/*        ServerPlayNetworking.registerGlobalReceiver(m.type().id(), (server, player, handler, buf, sender) -> {
            T payload = m.codec().decode(buf);
            server.execute(() -> m.handler().accept(player, payload));
        });
*///?}
    }

    private static <T extends CustomPacketPayload> void toClient(Messages.ToClient<T> m) {
//? if >=26.1 {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(m.type(), m.codec());
//?} else if >=1.21 {
/*        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(m.type(), m.codec());
*///?}
    }

    private static OtherSlot trinkets() {
        return FabricLoader.getInstance().isModLoaded(TrinketSlot.MOD) ? new TrinketSlot() : null;
    }

    @Override
    public String loader() {
        return "fabric";
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    @Override
    public void toServer(CustomPacketPayload payload) {
//? if >=1.21 {
        if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
//?} else {
/*        if (ClientPlayNetworking.canSend(payload.type().id())) ClientPlayNetworking.send(payload.type().id(), Messages.write(payload));
*///?}
    }

    @Override
    public void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
//? if >=1.21 {
        if (ServerPlayNetworking.canSend(player, payload.type())) ServerPlayNetworking.send(player, payload);
//?} else {
/*        if (ServerPlayNetworking.canSend(player, payload.type().id())) ServerPlayNetworking.send(player, payload.type().id(), Messages.write(payload));
*///?}
    }

//? if >=26.1 {
    @Override
    public boolean knows(ServerPlayer player, CustomPacketPayload payload) {
        return ServerPlayNetworking.canSend(player, payload.type());
    }
//?}

    @Override
    public MenuType<BagMenu> menuType() {
//? if >=26.1 {
        return new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<BagMenu, Integer>(BagMenu::new,
            net.minecraft.network.codec.ByteBufCodecs.VAR_INT.cast());
//?} else if >=1.21 {
/*        return new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<BagMenu, Integer>(BagMenu::new,
            net.minecraft.network.codec.ByteBufCodecs.VAR_INT.cast());
*///?} else {
/*        return new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<BagMenu>((id, inventory, buf) ->
            new BagMenu(id, inventory, buf.readVarInt()));
*///?}
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider menu, int opening) {
        player.openMenu(new Opening(menu, opening));
    }

    private record Opening(MenuProvider menu, int data) implements
//? if >=26.1 {
        net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<Integer> {
        @Override
        public Integer getScreenOpeningData(ServerPlayer player) {
            return data;
        }
//?} else if >=1.21 {
/*        net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory<Integer> {
        @Override
        public Integer getScreenOpeningData(ServerPlayer player) {
            return data;
        }
*///?} else {
/*        net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory {
        @Override
        public void writeScreenOpeningData(ServerPlayer player, net.minecraft.network.FriendlyByteBuf buf) {
            buf.writeVarInt(data);
        }
*///?}

        @Override
        public Component getDisplayName() {
            return menu.getDisplayName();
        }

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            return menu.createMenu(id, inventory, player);
        }
    }

    @Override
    public BlockEntityType<BagBlockEntity> blockEntityType(BiFunction<BlockPos, BlockState, BagBlockEntity> make, Block... blocks) {
        return FabricBlockEntityTypeBuilder.create(make::apply, blocks).build();
    }

    @Override
    public BackStore back() {
        return back;
    }

    @Override
    public OtherSlot otherSlot() {
        return trinkets;
    }
}
//?}
