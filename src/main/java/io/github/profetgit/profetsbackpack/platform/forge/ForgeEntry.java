package io.github.profetgit.profetsbackpack.platform.forge;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BackStore;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Life;
import io.github.profetgit.profetsbackpack.bag.Messages;
import io.github.profetgit.profetsbackpack.bag.OwnBackStore;
import io.github.profetgit.profetsbackpack.platform.Platform;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod(ProfetsBackpack.ID)
public final class ForgeEntry implements Platform {
    private final BackStore back = new OwnBackStore();
    private final SimpleChannel channel;

    public ForgeEntry(FMLJavaModLoadingContext context) {
        Platform.set(this);
        Config.load();
        RegisterEvent.getBus(context.getModBusGroup()).addListener(e -> Bags.register(new Bags.Registrar() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> void add(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends T> thing) {
                e.register(registry, ProfetsBackpack.id(name), (Supplier<T>) thing);
            }
        }));
        FMLCommonSetupEvent.getBus(context.getModBusGroup()).addListener(e -> {
            e.enqueueWork(Bags::ready);
        });
        BuildCreativeModeTabContentsEvent.BUS.addListener(e -> {
            if (e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) Bags.creative().forEach(e::accept);
        });
        channel = ChannelBuilder.named(ProfetsBackpack.id("main")).networkProtocolVersion(1)
            .acceptedVersions((status, version) -> true).simpleChannel();
        Messages.TO_SERVER.forEach(this::toServer);
        Messages.TO_CLIENT.forEach(this::toClient);
        ServerAboutToStartEvent.BUS.addListener(e -> Life.starting());
        TickEvent.ServerTickEvent.Post.BUS.addListener(e -> Life.tick(e.server()));
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(e -> Life.joined((ServerPlayer) e.getEntity()));
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(e -> Life.left((ServerPlayer) e.getEntity()));
        EntityJoinLevelEvent.BUS.addListener(e -> {
            if (e.getLevel() instanceof ServerLevel level) Life.loaded(e.getEntity(), level);
        });
        if (FMLEnvironment.dist.isClient()) ForgeClient.register(context);
    }

    private <T extends CustomPacketPayload> void toServer(Messages.ToServer<T> m) {
        channel.play().serverbound().addMain(m.kind(), m.codec().<RegistryFriendlyByteBuf>cast(), (payload, context) -> m.handler().accept(context.getSender(), payload));
    }

    private <T extends CustomPacketPayload> void toClient(Messages.ToClient<T> m) {
        channel.play().clientbound().addMain(m.kind(), m.codec().<RegistryFriendlyByteBuf>cast(), (payload, context) -> m.handler().accept(payload));
    }

    @Override
    public String loader() {
        return "forge";
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String id) {
        return ModList.isLoaded(id);
    }

    @Override
    public void toServer(CustomPacketPayload payload) {
        ForgeClient.send(channel, payload);
    }

    @Override
    public void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && channel.isRemotePresent(player.connection.getConnection())) {
            channel.send(payload, PacketDistributor.PLAYER.with(player));
        }
    }

    @Override
    public boolean knows(ServerPlayer player, CustomPacketPayload payload) {
        return player.connection != null && channel.isRemotePresent(player.connection.getConnection());
    }

    @Override
    public MenuType<BagMenu> menuType() {
        return IForgeMenuType.create((id, inventory, buf) -> new BagMenu(id, inventory, buf.readVarInt()));
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider menu, int opening) {
        player.openMenu(menu, buf -> buf.writeVarInt(opening));
    }

    @Override
    public BlockEntityType<BagBlockEntity> blockEntityType(BiFunction<BlockPos, BlockState, BagBlockEntity> make, Block... blocks) {
        return new BlockEntityType<>(make::apply, Set.of(blocks));
    }

    @Override
    public BackStore back() {
        return back;
    }
}
