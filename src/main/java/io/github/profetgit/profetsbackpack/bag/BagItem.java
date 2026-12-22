package io.github.profetgit.profetsbackpack.bag;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Used in the air it goes on your back; used on a block it stands there. */
public final class BagItem extends Item {
    /** Asks the server to open the worn bag; set by the client entry. */
    public static Runnable openWorn = () -> {};
    /** Whether this very stack is on the player's back; set by the client entry. */
    public static java.util.function.Predicate<ItemStack> isWorn = stack -> false;
    private final Block block;
    private final Tier tier;

    public BagItem(Block block, Tier tier, Properties properties) {
        super(properties);
        this.block = block;
        this.tier = tier;
    }

    public Tier tier() {
        return tier;
    }

    @Override
//? if >=26.1 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return putOn(level, player, hand);
    }
//?} else {
/*    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResult result = putOn(level, player, hand);
        return new net.minecraft.world.InteractionResultHolder<>(result, player.getItemInHand(hand));
    }
*///?}

    private static InteractionResult putOn(Level level, Player player, InteractionHand hand) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (!Bags.worn(player).isEmpty()) {
            if (!level.isClientSide()) Carry.say(player, "back_full");
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) Carry.wear(player, player.getItemInHand(hand));
        return Bags.done(level);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild()) return InteractionResult.PASS;
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!place.canPlace()) return InteractionResult.FAIL;
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        return Carry.place(player, place.getClickedPos(), context.getItemInHand()) ? Bags.done(context.getLevel()) : InteractionResult.FAIL;
    }

//? if >=26.1 {
    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag flag) {
        tooltip(stack, builder);
    }
//?} else if >=1.21 {
/*    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> lines, TooltipFlag flag) {
        tooltip(stack, lines::add);
    }
*///?} else {
/*    @Override
    public void appendHoverText(ItemStack stack, Level level, java.util.List<Component> lines, TooltipFlag flag) {
        tooltip(stack, lines::add);
    }
*///?}

    private void tooltip(ItemStack stack, Consumer<Component> builder) {
        builder.accept(Component.translatable(isWorn.test(stack) ? "tooltip.profets_backpack.bag_worn" : "tooltip.profets_backpack.bag").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.profets_backpack.bag_size", tier.rows(), tier.gadgetSlots).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Right-click with an empty cursor on the back slot opens the bag, in survival and creative alike. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !other.isEmpty() || !(slot instanceof BackSlot)) return false;
        if (player.level().isClientSide()) openWorn.run();
        return true;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    Block block() {
        return block;
    }
}
