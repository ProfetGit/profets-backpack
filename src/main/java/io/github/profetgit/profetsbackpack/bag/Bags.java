package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.Registry;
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
    /** What is in the bag. */
    public static final Comp<List<ItemStack>> CONTENTS = Comp.contents();
    /** The canvas colour: absent means the undyed green. */
    public static final Comp<DyeColor> COLOR = Comp.dye("color");
    /** The hung lantern, one stack in a one-slot container; absent means none. */
    public static final Comp<List<ItemStack>> LANTERN = Comp.stacks("lantern");
    /** The tool strapped to the side, one stack in a one-slot container; absent means none. */
    public static final Comp<List<ItemStack>> TOOL = Comp.stacks("tool");
    /** The gadgets in the side slots, one stack per slot; absent means none. */
    public static final Comp<List<ItemStack>> GADGETS = Comp.stacks("gadgets");
    /** Whether the magnet is switched on; absent means on. */
    public static final Comp<Boolean> MAGNET_ON = Comp.flag("magnet");
    /** What Deep Pockets hold beyond a normal stack, one number per slot: the game itself refuses to save bigger stacks. */
    public static final Comp<List<Integer>> EXTRA = Comp.numbers("extra");
    /** On a magnet or void gadget: the items it is set to. */
    public static final Comp<List<ItemStack>> FILTER = Comp.stacks("filter");
    /** On a magnet: its list is what it leaves lying; absent means the list is all it takes. */
    public static final Comp<Boolean> EXCEPT = Comp.flag("filter_except");
    public static final TagKey<Item> LANTERNS = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("lanterns"));
    public static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM, ProfetsBackpack.id("strap_tools"));
    /** These exist once the loader is at that kind of thing ({@link #register}): Forge refuses to make them any earlier. */
    public static MenuType<BagMenu> MENU;

    private static final Block[] BLOCKS = new Block[Tier.values().length];
    private static final Item[] ITEMS = new Item[Tier.values().length];

    public static BlockEntityType<BagBlockEntity> BLOCK_ENTITY;

    private static Block makeBlock(Tier tier) {
        BlockBehaviour.Properties how = BlockBehaviour.Properties.of()
//? if >=1.21.2 {
            .setId(ResourceKey.create(Registries.BLOCK, ProfetsBackpack.id(tier.id)))
//?}
            .strength(0.6F, 3600000.0F).sound(BlockSoundSets.WOOL).noOcclusion().forceSolidOn().noLootTable()
            .lightLevel(state -> state.getValue(BagBlock.LIGHT));
        return BLOCKS[tier.ordinal()] = new BagBlock(tier, how);
    }

    private static Item makeItem(Tier tier) {
        Item.Properties how = new Item.Properties()
//? if >=1.21.2 {
            .setId(ResourceKey.create(Registries.ITEM, ProfetsBackpack.id(tier.id)))
//?}
//? if >=1.21 {
            .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
//?}
            .stacksTo(1).fireResistant();
        return ITEMS[tier.ordinal()] = new BagItem(block(tier), tier, how);
    }

    private static final OtherSlot OTHER = Platform.get().otherSlot();

    private Bags() {}

    /** The bag on a player's or an armour stand's back, or empty. */
    public static ItemStack worn(LivingEntity wearer) {
        ItemStack stack = Platform.get().back().get(wearer);
        if (!stack.isEmpty()) return stack;
        return OTHER != null && wearer instanceof Player player ? OTHER.worn(player) : ItemStack.EMPTY;
    }

    /** Puts a bag on an empty back: into Trinkets' or Curios' back slot where there is one, else into our own. */
    static void wear(LivingEntity wearer, ItemStack bag) {
        if (OTHER != null && wearer instanceof Player player && OTHER.put(player, bag)) return;
        put(wearer, bag);
    }

    /** Our own slot, whatever is in it; empty takes the bag off. */
    public static void put(LivingEntity wearer, ItemStack bag) {
        Platform.get().back().set(wearer, bag);
    }

    /** Takes the bag off, from whichever slot it is in. */
    static ItemStack takeOff(LivingEntity wearer) {
        ItemStack own = Platform.get().back().get(wearer);
        put(wearer, ItemStack.EMPTY);
        if (!own.isEmpty()) return own;
        return OTHER != null && wearer instanceof Player player ? OTHER.take(player) : ItemStack.EMPTY;
    }

    /** Whether Trinkets' or Curios' back slot stands in for ours. */
    public static boolean slotElsewhere(Player player) {
        return OTHER != null && OTHER.has(player);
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
        return Comp.one(LANTERN, bag);
    }

    /** The tool strapped to a bag stack, or empty. */
    public static ItemStack tool(ItemStack bag) {
        return Comp.one(TOOL, bag);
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
        if (Platform.get().back().get(player) == worn) put(player, worn);
        else if (OTHER != null) OTHER.changed(player);
    }

    /** The dye on a bag stack, or null for the green canvas. */
    public static DyeColor color(ItemStack stack) {
        return COLOR.get(stack);
    }

    public static boolean isBag(ItemStack stack) {
        return stack.getItem() instanceof BagItem;
    }

    /** A click that worked: the client swings the arm, the server says so without a second swing. */
    static net.minecraft.world.InteractionResult done(Level level) {
//? if >=26.1 {
        return net.minecraft.world.InteractionResult.SUCCESS;
//?} else {
/*        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide());
*///?}
    }

    /** A held dyed bag in a water cauldron loses its colour and costs one layer, like leather armour. */
//? if >=26.1 {
    private static net.minecraft.world.InteractionResult wash(BlockState state, Level level, BlockPos pos, Player player,
                                                              net.minecraft.world.InteractionHand hand, ItemStack stack) {
        if (!COLOR.has(stack)) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            COLOR.remove(stack);
            player.awardStat(net.minecraft.stats.Stats.CLEAN_ARMOR);
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }
//?} else if >=1.21 {
/*    private static net.minecraft.world.ItemInteractionResult wash(BlockState state, Level level, BlockPos pos, Player player,
                                                                  net.minecraft.world.InteractionHand hand, ItemStack stack) {
        if (!COLOR.has(stack)) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide()) {
            COLOR.remove(stack);
            player.awardStat(net.minecraft.stats.Stats.CLEAN_ARMOR);
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
*///?} else {
/*    private static net.minecraft.world.InteractionResult wash(BlockState state, Level level, BlockPos pos, Player player,
                                                              net.minecraft.world.InteractionHand hand, ItemStack stack) {
        if (!COLOR.has(stack)) return net.minecraft.world.InteractionResult.PASS;
        if (!level.isClientSide()) {
            COLOR.remove(stack);
            player.awardStat(net.minecraft.stats.Stats.CLEAN_ARMOR);
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide());
    }
*///?}

    /** Registers one thing under our own name, when the loader is at that kind of thing. */
    public interface Registrar {
        <T> void add(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends T> thing);
    }

    /** NeoForge and Forge call this once per kind of thing and take what fits, Fabric once for all. */
    public static void register(Registrar to) {
//? if >=1.21 {
        Map<String, Comp<?>> kept = Map.of("color", COLOR, "lantern", LANTERN, "tool", TOOL, "gadgets", GADGETS, "magnet", MAGNET_ON,
            "extra", EXTRA, "filter", FILTER, "filter_except", EXCEPT);
        kept.forEach((name, comp) -> to.add(Registries.DATA_COMPONENT_TYPE, name, () -> (net.minecraft.core.component.DataComponentType<?>) comp.type));
//?}
        Gadgets.register(to);
        for (Tier tier : Tier.values()) {
            to.add(Registries.BLOCK, tier.id, () -> makeBlock(tier));
            to.add(Registries.ITEM, tier.id, () -> makeItem(tier));
        }
//? if <26.1 {
/*        to.add(Registries.RECIPE_SERIALIZER, "refit", io.github.profetgit.profetsbackpack.old.Refit::serializer);
*///?}
        to.add(Registries.MENU, "bag", () -> MENU = Platform.get().menuType());
        to.add(Registries.BLOCK_ENTITY_TYPE, "leather_backpack", () -> BLOCK_ENTITY = Platform.get().blockEntityType(BagBlockEntity::new, BLOCKS));
    }

    /** Once everything is registered. */
    public static void ready() {
        for (Tier tier : Tier.values()) {
            Item.BY_BLOCK.put(block(tier), item(tier));
//? if >=26.1 {
            ((io.github.profetgit.profetsbackpack.mixin.DispatcherInvoker) (Object) net.minecraft.core.cauldron.CauldronInteractions.WATER)
                .profets$put(item(tier), Bags::wash);
//?} else if >=1.21 {
/*            net.minecraft.core.cauldron.CauldronInteraction.WATER.map().put(item(tier), Bags::wash);
*///?} else {
/*            net.minecraft.core.cauldron.CauldronInteraction.WATER.put(item(tier), Bags::wash);
*///?}
        }
    }

    /** What goes on the creative tab of tools, in order. */
    public static List<Item> creative() {
        List<Item> all = new ArrayList<>();
        for (Tier tier : Tier.values()) all.add(item(tier));
        all.addAll(List.of(Gadgets.MAGNET, Gadgets.REFILL, Gadgets.BEDROLL, Gadgets.SNACK, Gadgets.CRAFTING, Gadgets.POCKETS, Gadgets.VOID));
        return all;
    }
}
