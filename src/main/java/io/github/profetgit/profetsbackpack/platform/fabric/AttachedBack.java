package io.github.profetgit.profetsbackpack.platform.fabric;

//? if fabric && >=1.21 {
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BackStore;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The worn bag as a Fabric attachment: saved, copied on death and sent to the clients by Fabric. */
final class AttachedBack implements BackStore {
    private static final AttachmentType<ItemStack> BACK = AttachmentRegistry.create(ProfetsBackpack.id("back"), b -> b
        .persistent(ItemStack.CODEC)
        .copyOnDeath()
        .syncWith(ItemStack.STREAM_CODEC, AttachmentSyncPredicate.all()));

    @Override
    public ItemStack get(LivingEntity wearer) {
        ItemStack bag = wearer.getAttached(BACK);
        return bag == null ? ItemStack.EMPTY : bag;
    }

    @Override
    public void set(LivingEntity wearer, ItemStack bag) {
        // only a change of the attachment is sent, and the same stack again is none
        wearer.removeAttached(BACK);
        if (!bag.isEmpty()) wearer.setAttached(BACK, bag);
    }
}
//?}
