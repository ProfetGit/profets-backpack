package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Everything the mod registers, and the back slot. */
public final class Bags {
    /** The canvas colour: absent means the undyed green. */
    public static final DataComponentType<DyeColor> COLOR = DataComponentType.<DyeColor>builder()
        .persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC).build();

    /** The hung lantern, one stack in a one-slot container; absent means none. */
    public static final DataComponentType<ItemContainerContents> LANTERN = DataComponentType.<ItemContainerContents>builder()
        .persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build();
    /** The gadgets in the side slots, one stack per slot; absent means none. */
    public static final DataComponentType<ItemContainerContents> GADGETS = DataComponentType.<ItemContainerContents>builder()
        .persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build();
    /** Whether the magnet is switched on; absent means on. */
    public static final DataComponentType<Boolean> MAGNET_ON = DataComponentType.<Boolean>builder()
        .persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();
    public static final TagKey<Item> LANTERNS = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("lanterns"));
    public static final ExtendedMenuType<BagMenu, Integer> MENU = new ExtendedMenuType<>(
        (id, inventory, tier) -> new BagMenu(id, inventory, Tier.values()[tier]), ByteBufCodecs.VAR_INT.cast());

    private static final Block[] BLOCKS = new Block[Tier.values().length];
    private static final Item[] ITEMS = new Item[Tier.values().length];

    static {
        for (Tier tier : Tier.values()) {
            ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, ProfetsBackpack.id(tier.id));
            ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, ProfetsBackpack.id(tier.id));
            Block block = new BagBlock(tier, BlockBehaviour.Properties.of()
                .setId(blockKey).strength(0.6F, 3600000.0F).sound(BlockSoundSets.WOOL).noOcclusion().forceSolidOn().noLootTable()
                .lightLevel(state -> state.getValue(BagBlock.LIGHT)));
            BLOCKS[tier.ordinal()] = block;
            ITEMS[tier.ordinal()] = new BagItem(block, tier, new Item.Properties().setId(itemKey).stacksTo(1).fireResistant()
                .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
        }
    }

    public static final Block BLOCK = BLOCKS[0];
    public static final Item ITEM = ITEMS[0];
    public static final BlockEntityType<BagBlockEntity> BLOCK_ENTITY = FabricBlockEntityTypeBuilder.create(BagBlockEntity::new, BLOCKS).build();

    /** The back slot: saved with the player, seen by everyone who sees the player. */
    public static final AttachmentType<ItemStack> BACK = AttachmentRegistry.create(ProfetsBackpack.id("back"), b -> b
        .persistent(ItemStack.CODEC)
        // a death that drops the bag removes it first, so only a kept bag is copied
        .copyOnDeath()
        .syncWith(ItemStack.STREAM_CODEC, AttachmentSyncPredicate.all()));

    private Bags() {}

    public static ItemStack worn(Player player) {
        ItemStack stack = player.getAttached(BACK);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    public static Block block(Tier tier) {
        return BLOCKS[tier.ordinal()];
    }

    public static Item item(Tier tier) {
        return ITEMS[tier.ordinal()];
    }

    public static boolean isLantern(ItemStack stack) {
        return stack.is(LANTERNS);
    }

    /** The lantern hung on a bag stack, or empty. */
    public static ItemStack lantern(ItemStack bag) {
        ItemContainerContents contents = bag.get(LANTERN);
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    /** Light the hung lantern gives, 0 for none. */
    public static int light(ItemStack bag) {
        ItemStack lantern = lantern(bag);
        return lantern.getItem() instanceof BlockItem block ? block.getBlock().defaultBlockState().getLightEmission() : 0;
    }

    /** A bag stack changed in place: tell the clients who see it worn (the attachment only syncs when set). */
    public static void resync(Player player, ItemStack worn) {
        if (worn.isEmpty() || player.level().isClientSide()) return;
        if (player.getAttached(BACK) != worn) return;
        player.removeAttached(BACK);
        player.setAttached(BACK, worn);
    }

    /** The dye on a bag stack, or null for the green canvas. */
    public static DyeColor color(ItemStack stack) {
        return stack.get(COLOR);
    }

    public static boolean isBag(ItemStack stack) {
        return stack.getItem() instanceof BagItem;
    }

    /** A held dyed bag in a water cauldron loses its colour and costs one layer, like leather armour. */
    private static net.minecraft.world.InteractionResult wash(BlockState state, Level level, BlockPos pos, Player player,
                                                              net.minecraft.world.InteractionHand hand, ItemStack stack) {
        if (!stack.has(COLOR)) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            stack.remove(COLOR);
            player.awardStat(net.minecraft.stats.Stats.CLEAN_ARMOR);
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("color"), COLOR);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("lantern"), LANTERN);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("gadgets"), GADGETS);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("magnet"), MAGNET_ON);
        Gadgets.register();
        Registry.register(BuiltInRegistries.MENU, ProfetsBackpack.id("bag"), MENU);
        for (Tier tier : Tier.values()) {
            Registry.register(BuiltInRegistries.BLOCK, ProfetsBackpack.id(tier.id), block(tier));
            Registry.register(BuiltInRegistries.ITEM, ProfetsBackpack.id(tier.id), item(tier));
            Item.BY_BLOCK.put(block(tier), item(tier));
        }
        for (Tier tier : Tier.values()) {
            ((io.github.profetgit.profetsbackpack.mixin.DispatcherInvoker) (Object) net.minecraft.core.cauldron.CauldronInteractions.WATER)
                .profets$put(item(tier), Bags::wash);
        }
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ProfetsBackpack.id("leather_backpack"), BLOCK_ENTITY);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> {
            for (Tier tier : Tier.values()) out.accept(item(tier));
        });
    }
}
