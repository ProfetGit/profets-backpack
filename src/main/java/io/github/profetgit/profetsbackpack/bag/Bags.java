package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Everything the mod registers, and the back slot. */
public final class Bags {
    public static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, ProfetsBackpack.id("leather_backpack"));
    public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, ProfetsBackpack.id("leather_backpack"));

    public static final Block BLOCK = new BagBlock(BlockBehaviour.Properties.of()
        .setId(BLOCK_KEY).strength(0.6F, 3600000.0F).sound(BlockSoundSets.WOOL).noOcclusion().forceSolidOn().noLootTable());
    public static final Item ITEM = new BagItem(BLOCK, new Item.Properties().setId(ITEM_KEY).stacksTo(1).fireResistant()
        .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    public static final BlockEntityType<BagBlockEntity> BLOCK_ENTITY = FabricBlockEntityTypeBuilder.create(BagBlockEntity::new, BLOCK).build();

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

    public static void register() {
        Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY, BLOCK);
        Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, ITEM);
        Item.BY_BLOCK.put(BLOCK, ITEM);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ProfetsBackpack.id("leather_backpack"), BLOCK_ENTITY);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> out.accept(ITEM));
    }
}
