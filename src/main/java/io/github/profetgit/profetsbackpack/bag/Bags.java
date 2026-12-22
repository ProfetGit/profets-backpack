package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import java.util.List;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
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
    /** The tool strapped to the side, one stack in a one-slot container; absent means none. */
    public static final DataComponentType<ItemContainerContents> TOOL = DataComponentType.<ItemContainerContents>builder()
        .persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build();
    /** The gadgets in the side slots, one stack per slot; absent means none. */
    public static final DataComponentType<ItemContainerContents> GADGETS = DataComponentType.<ItemContainerContents>builder()
        .persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build();
    /** Whether the magnet is switched on; absent means on. */
    public static final DataComponentType<Boolean> MAGNET_ON = DataComponentType.<Boolean>builder()
        .persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();
    /** What Deep Pockets hold beyond a normal stack, one number per slot: the game itself refuses to save bigger stacks. */
    public static final DataComponentType<List<Integer>> EXTRA = DataComponentType.<List<Integer>>builder()
        .persistent(com.mojang.serialization.Codec.INT.listOf()).networkSynchronized(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list())).build();
    /** On a magnet or void gadget: the items it is set to. */
    public static final DataComponentType<ItemContainerContents> FILTER = DataComponentType.<ItemContainerContents>builder()
        .persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build();
    /** On a magnet: its list is what it leaves lying; absent means the list is all it takes. */
    public static final DataComponentType<Boolean> EXCEPT = DataComponentType.<Boolean>builder()
        .persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();
    public static final TagKey<Item> LANTERNS = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("lanterns"));
    public static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM, ProfetsBackpack.id("strap_tools"));
    public static final ExtendedMenuType<BagMenu, Integer> MENU = new ExtendedMenuType<>(
        BagMenu::new, ByteBufCodecs.VAR_INT.cast());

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

    private static final boolean TRINKETS = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("trinkets_updated");

    private Bags() {}

    /** The bag on a player's or an armour stand's back, or empty. */
    public static ItemStack worn(LivingEntity wearer) {
        ItemStack stack = wearer.getAttached(BACK);
        if (stack != null && !stack.isEmpty()) return stack;
        return TRINKETS && wearer instanceof Player player ? TrinketSlot.worn(player) : ItemStack.EMPTY;
    }

    /** Puts a bag on an empty back: into Trinkets' back slot where there is one, else into our own. */
    static void wear(LivingEntity wearer, ItemStack bag) {
        if (TRINKETS && wearer instanceof Player player && TrinketSlot.put(player, bag)) return;
        wearer.setAttached(BACK, bag);
    }

    /** Takes the bag off, from whichever slot it is in. */
    static ItemStack takeOff(LivingEntity wearer) {
        ItemStack own = wearer.removeAttached(BACK);
        if (own != null && !own.isEmpty()) return own;
        return TRINKETS && wearer instanceof Player player ? TrinketSlot.take(player) : ItemStack.EMPTY;
    }

    /** Whether Trinkets' back slot stands in for ours. */
    public static boolean slotElsewhere(Player player) {
        return TRINKETS && TrinketSlot.has(player);
    }

    public static Block block(Tier tier) {
        return BLOCKS[tier.ordinal()];
    }

    public static Item item(Tier tier) {
        return ITEMS[tier.ordinal()];
    }

    public static boolean isLantern(ItemStack stack) {
        return stack.is(LANTERNS) || stack.getItem() instanceof BlockItem item && item.getBlock() instanceof LanternBlock;
    }

    /** What the strap takes: the listed tools, and anything another mod made that digs. */
    public static boolean isTool(ItemStack stack) {
        return stack.is(TOOLS) || stack.getMaxStackSize() == 1 && stack.has(DataComponents.TOOL);
    }

    /** The lantern hung on a bag stack, or empty. */
    public static ItemStack lantern(ItemStack bag) {
        ItemContainerContents contents = bag.get(LANTERN);
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    /** The tool strapped to a bag stack, or empty. */
    public static ItemStack tool(ItemStack bag) {
        ItemContainerContents contents = bag.get(TOOL);
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    /** Light the hung lantern gives, 0 for none. */
    public static int light(ItemStack bag) {
        ItemStack lantern = lantern(bag);
        return lantern.getItem() instanceof BlockItem block ? block.getBlock().defaultBlockState().getLightEmission() : 0;
    }

    /** The bag with the brightest lantern someone has on, on the back or in a hand; empty when none shines. */
    public static ItemStack shining(LivingEntity who) {
        ItemStack best = ItemStack.EMPTY;
        int most = 0;
        for (int i = 0; i < 3; i++) {
            ItemStack bag = i == 0 ? worn(who) : i == 1 ? who.getMainHandItem() : who.getOffhandItem();
            int light = isBag(bag) ? light(bag) : 0;
            if (light <= most) continue;
            most = light;
            best = bag;
        }
        return best;
    }

    /** A bag stack changed in place: tell the clients who see it worn (the attachment only syncs when set). */
    public static void resync(Player player, ItemStack worn) {
        if (worn.isEmpty() || player.level().isClientSide()) return;
        if (player.getAttached(BACK) != worn) {
            if (TRINKETS) TrinketSlot.changed(player);
            return;
        }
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
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("tool"), TOOL);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("gadgets"), GADGETS);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("magnet"), MAGNET_ON);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("extra"), EXTRA);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("filter"), FILTER);
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ProfetsBackpack.id("filter_except"), EXCEPT);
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
