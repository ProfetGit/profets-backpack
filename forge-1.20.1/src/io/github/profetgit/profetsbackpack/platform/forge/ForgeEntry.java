package io.github.profetgit.profetsbackpack.platform.forge;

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
import java.nio.file.Path;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegisterEvent;
import io.github.profetgit.profetsbackpack.old.net.CustomPacketPayload;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(ProfetsBackpack.ID)
public final class ForgeEntry implements Platform {
    private final BackStore back = new OwnBackStore();
    private final SimpleChannel channel;
    private int messages;

    public ForgeEntry() {
        Platform.set(this);
        Config.load();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((RegisterEvent e) -> Bags.register(new Bags.Registrar() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> void add(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends T> thing) {
                e.register(registry, ProfetsBackpack.id(name), (Supplier<T>) thing);
            }
        }));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Bags::ready));
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) Bags.creative().forEach(item -> e.accept(() -> item));
        });
        channel = NetworkRegistry.newSimpleChannel(ProfetsBackpack.id("main"), () -> "1", version -> true, version -> true);
        Messages.TO_SERVER.forEach(this::toServer);
        Messages.TO_CLIENT.forEach(this::toClient);
        MinecraftForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> Life.starting());
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) Life.tick(e.getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> Life.joined((ServerPlayer) e.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> Life.left((ServerPlayer) e.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getLevel() instanceof ServerLevel level) Life.loaded(e.getEntity(), level);
        });
        if (FMLEnvironment.dist.isClient()) ForgeClient.register(modBus);
    }

    private <T extends CustomPacketPayload> void toServer(Messages.ToServer<T> m) {
        channel.registerMessage(messages++, m.kind(), (payload, buf) -> m.codec().encode(buf, payload), buf -> m.codec().decode(buf), (payload, context) -> {
            context.get().enqueueWork(() -> m.handler().accept(context.get().getSender(), payload));
            context.get().setPacketHandled(true);
        });
    }

    private <T extends CustomPacketPayload> void toClient(Messages.ToClient<T> m) {
        channel.registerMessage(messages++, m.kind(), (payload, buf) -> m.codec().encode(buf, payload), buf -> m.codec().decode(buf), (payload, context) -> {
            context.get().enqueueWork(() -> m.handler().accept(payload));
            context.get().setPacketHandled(true);
        });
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
        return ModList.get().isLoaded(id);
    }

    @Override
    public void toServer(CustomPacketPayload payload) {
        ForgeClient.send(channel, payload);
    }

    @Override
    public void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection == null || !channel.isRemotePresent(player.connection.connection)) return;
        channel.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    @Override
    public MenuType<BagMenu> menuType() {
        return IForgeMenuType.create((id, inventory, buf) -> new BagMenu(id, inventory, buf.readVarInt()));
    }

    @Override
    public void openMenu(ServerPlayer player, MenuProvider menu, int opening) {
        NetworkHooks.openScreen(player, menu, buf -> buf.writeVarInt(opening));
    }

    @Override
    public BlockEntityType<BagBlockEntity> blockEntityType(BiFunction<BlockPos, BlockState, BagBlockEntity> make, Block... blocks) {
        return BlockEntityType.Builder.of(make::apply, blocks).build(null);
    }

    @Override
    public BackStore back() {
        return back;
    }

    @Override
    public OtherSlot otherSlot() {
        return isModLoaded(CurioSlot.MOD) ? new CurioSlot() : null;
    }
}
