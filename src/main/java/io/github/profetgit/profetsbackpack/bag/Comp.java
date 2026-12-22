package io.github.profetgit.profetsbackpack.bag;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.component.ItemContainerContents;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?}

/**
 * One thing a bag or gadget stack remembers, whichever way the game stores such things: a data component, or before those
 * existed a tag in the stack's own data. Absent reads as null.
 */
public final class Comp<T> {
    private final Function<ItemStack, T> read;
    private final BiConsumer<ItemStack, T> write;
    /** The data component to register, or null for the game's own and where there are none. */
    public final Object type;

    private Comp(Object type, Function<ItemStack, T> read, BiConsumer<ItemStack, T> write) {
        this.type = type;
        this.read = read;
        this.write = write;
    }

    public T get(ItemStack stack) {
        return read.apply(stack);
    }

    public T getOr(ItemStack stack, T fallback) {
        T value = get(stack);
        return value == null ? fallback : value;
    }

    public boolean has(ItemStack stack) {
        return get(stack) != null;
    }

    public void set(ItemStack stack, T value) {
        write.accept(stack, value);
    }

    public void remove(ItemStack stack) {
        write.accept(stack, null);
    }

    /** The stacks in it that aren't empty; none when it is absent. */
    public static List<ItemStack> filled(Comp<List<ItemStack>> comp, ItemStack stack) {
        List<ItemStack> all = new ArrayList<>(comp.getOr(stack, List.of()));
        all.removeIf(ItemStack::isEmpty);
        return all;
    }

    /** The first stack in it, or empty. */
    public static ItemStack one(Comp<List<ItemStack>> comp, ItemStack stack) {
        List<ItemStack> all = comp.get(stack);
        return all == null || all.isEmpty() ? ItemStack.EMPTY : all.get(0);
    }

//? if >=1.21 {
    private static <V, T> Comp<T> of(DataComponentType<V> type, Function<V, T> out, Function<T, V> in) {
        return new Comp<>(type, stack -> {
            V value = stack.get(type);
            return value == null ? null : out.apply(value);
        }, (stack, value) -> {
            if (value == null) stack.remove(type);
            else stack.set(type, in.apply(value));
        });
    }

    private static <V> Comp<V> of(Codec<V> codec, StreamCodec<? super RegistryFriendlyByteBuf, V> stream) {
        return of(DataComponentType.<V>builder().persistent(codec).networkSynchronized(stream).build(), v -> v, v -> v);
    }

    private static Comp<List<ItemStack>> stacks(DataComponentType<ItemContainerContents> type) {
//? if >=26.1 {
        return of(type, c -> c.itemCopies().toList(), ItemContainerContents::fromItems);
//?} else {
/*        return of(type, c -> c.stream().map(ItemStack::copy).toList(), ItemContainerContents::fromItems);
*///?}
    }

    /** A list of stacks, empty ones holding their place. */
    static Comp<List<ItemStack>> stacks(String name) {
        return stacks(DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
            .networkSynchronized(ItemContainerContents.STREAM_CODEC).build());
    }

    /** What the game itself keeps a shulker box's things in. */
    static Comp<List<ItemStack>> contents() {
        Comp<List<ItemStack>> c = stacks(DataComponents.CONTAINER);
        return new Comp<>(null, c.read, c.write);
    }

    static Comp<Boolean> flag(String name) {
        return of(Codec.BOOL, ByteBufCodecs.BOOL);
    }

    static Comp<List<Integer>> numbers(String name) {
        return of(Codec.INT.listOf(), ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()));
    }

    static Comp<DyeColor> dye(String name) {
        return of(DyeColor.CODEC, DyeColor.STREAM_CODEC);
    }
//?} else {
/*    // everything sits under one tag named like the mod
    private static final String ROOT = "profets_backpack";

    private static <T> Comp<T> tag(String name, Function<Tag, T> out, Function<T, Tag> in) {
        return new Comp<>(null, stack -> {
            CompoundTag root = stack.getTagElement(ROOT);
            return root == null || !root.contains(name) ? null : out.apply(root.get(name));
        }, (stack, value) -> {
            if (value != null) {
                stack.getOrCreateTagElement(ROOT).put(name, in.apply(value));
                return;
            }
            CompoundTag root = stack.getTagElement(ROOT);
            if (root == null) return;
            root.remove(name);
            if (root.isEmpty()) stack.removeTagKey(ROOT);
        });
    }

    static Comp<List<ItemStack>> stacks(String name) {
        return tag(name, tag -> {
            List<ItemStack> all = new ArrayList<>();
            for (Tag each : (ListTag) tag) {
                CompoundTag entry = (CompoundTag) each;
                int slot = entry.getInt("slot");
                while (all.size() <= slot) all.add(ItemStack.EMPTY);
                all.set(slot, ItemStack.of(entry.getCompound("item")));
            }
            return all;
        }, stacks -> {
            ListTag all = new ListTag();
            for (int i = 0; i < stacks.size(); i++) {
                if (stacks.get(i).isEmpty()) continue;
                CompoundTag entry = new CompoundTag();
                entry.putInt("slot", i);
                entry.put("item", stacks.get(i).save(new CompoundTag()));
                all.add(entry);
            }
            return all;
        });
    }

    static Comp<List<ItemStack>> contents() {
        return stacks("contents");
    }

    static Comp<Boolean> flag(String name) {
        return tag(name, tag -> ((net.minecraft.nbt.NumericTag) tag).getAsByte() != 0, net.minecraft.nbt.ByteTag::valueOf);
    }

    static Comp<List<Integer>> numbers(String name) {
        return tag(name, tag -> java.util.Arrays.stream(((net.minecraft.nbt.IntArrayTag) tag).getAsIntArray()).boxed().toList(), net.minecraft.nbt.IntArrayTag::new);
    }

    static Comp<DyeColor> dye(String name) {
        return tag(name, tag -> DyeColor.byName(tag.getAsString(), null), color -> net.minecraft.nbt.StringTag.valueOf(color.getSerializedName()));
    }
*///?}
}
