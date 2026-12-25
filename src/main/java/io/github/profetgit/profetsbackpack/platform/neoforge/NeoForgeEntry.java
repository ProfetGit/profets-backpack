package io.github.profetgit.profetsbackpack.platform.neoforge;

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
import io.github.profetgit.profetsbackpack.platform.compat.CurioSlot;
//? if >=26.1 {
import io.github.profetgit.profetsbackpack.platform.compat.Slots;
import io.github.profetgit.profetsbackpack.platform.compat.TrinketSlot;
//?}
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(ProfetsBackpack.ID)
public final class NeoForgeEntry implements Platform {
    private final BackStore back = new OwnBackStore();

    public NeoForgeEntry(IEventBus modBus) {
        Platform.set(this);
        Config.load();
        modBus.addListener((RegisterEvent e) -> Bags.register(new Bags.Registrar() {
            @Override
            public <T> void add(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends T> thing) {
                e.register(registry, ProfetsBackpack.id(name), thing::get);
            }
        }));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Bags::ready));
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) Bags.creative().forEach(e::accept);
        });
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            PayloadRegistrar to = e.registrar("1").optional();
            Messages.TO_SERVER.forEach(m -> toServer(to, m));
            Messages.TO_CLIENT.forEach(m -> toClient(to, m));
        });
        // pipes and the like of other mods see a bag as the chest it is
//? if >=1.21.9 {
        modBus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.Item.BLOCK, Bags.BLOCK_ENTITY,
            (bag, side) -> net.neoforged.neoforge.transfer.item.VanillaContainerWrapper.of(bag)));
//?} else {
/*        modBus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Bags.BLOCK_ENTITY,
            (bag, side) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(bag)));
*///?}
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> Life.starting());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> Life.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> Life.joined((ServerPlayer) e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Life.left((ServerPlayer) e.getEntity()));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getLevel() instanceof ServerLevel level) Life.loaded(e.getEntity(), level);
        });
//? if >=1.21.9 {
        boolean client = FMLEnvironment.getDist().isClient();
//?} else {
/*        boolean client = FMLEnvironment.dist.isClient();
*///?}
        if (client) NeoForgeClient.register(modBus);
    }

    private static <T extends CustomPacketPayload> void toServer(PayloadRegistrar to, Messages.ToServer<T> m) {
        to.playToServer(m.type(), m.codec(), (payload, context) -> m.handler().accept((ServerPlayer) context.player(), payload));
    }

    private static <T extends CustomPacketPayload> void toClient(PayloadRegistrar to, Messages.ToClient<T> m) {
        to.playToClient(m.type(), m.codec(), (payload, context) -> m.handler().accept(payload));
    }

    @Override
    public String loader() {
        return "neoforge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String id) {
        return ModList.get().isLoaded(id);
    }

    @Override
    public void toServer(CustomPacketPayload payload) {
        NeoForgeClient.send(payload);
    }

    @Override
    public void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload)) PacketDistributor.sendToPlayer(player, payload);
    }

//? if >=26.1 {
    @Override
    public boolean knows(ServerPlayer player, CustomPacketPayload payload) {
        return player.connection != null && player.connection.hasChannel(payload);
    }
//?}

    @Override
    public MenuType<BagMenu> menuType() {
        return IMenuTypeExtension.create((id, inventory, buf) -> new BagMenu(id, inventory, buf.readVarInt()));
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider menu, int opening) {
//? if >=26.4 {
        player.openMenu(new Opening(menu, opening));
//?} else {
/*        player.openMenu(menu, buf -> buf.writeVarInt(opening));
*///?}
    }

//? if >=26.4 {
    private record Opening(MenuProvider menu, int data) implements MenuProvider {
        @Override
        public void writeClientSideData(AbstractContainerMenu made, RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(data);
        }

        @Override
        public Component getDisplayName() {
            return menu.getDisplayName();
        }

        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            return menu.createMenu(id, inventory, player);
        }
    }
//?}

    @Override
    public BlockEntityType<BagBlockEntity> blockEntityType(BiFunction<BlockPos, BlockState, BagBlockEntity> make, Block... blocks) {
//? if >=1.21.2 {
        return new BlockEntityType<>(make::apply, Set.of(blocks));
//?} else {
/*        return BlockEntityType.Builder.of(make::apply, blocks).build(null);
*///?}
    }

    @Override
    public BackStore back() {
        return back;
    }

    @Override
    public OtherSlot otherSlot() {
        OtherSlot curios = isModLoaded(CurioSlot.MOD) ? new CurioSlot() : null;
//? if >=26.1 {
        if (isModLoaded(TrinketSlot.MOD)) return curios == null ? new TrinketSlot() : new Slots.Several(List.of(curios, new TrinketSlot()));
//?}
        return curios;
    }
}
