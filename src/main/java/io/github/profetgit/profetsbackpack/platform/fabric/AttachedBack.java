package io.github.profetgit.profetsbackpack.platform.fabric;

//? if fabric && >=1.21 {
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.OwnBackStore;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The worn bag as a Fabric attachment on the server, saved and copied on death by Fabric. Clients hear of it from our own
 * message: Fabric's sync encodes while the player is still being read, where Polymer has no connection to encode for.
 */
final class AttachedBack extends OwnBackStore {
    private static final AttachmentType<ItemStack> BACK = AttachmentRegistry.create(ProfetsBackpack.id("back"), b -> b
        .persistent(ItemStack.CODEC)
        .copyOnDeath());

    @Override
    public ItemStack get(LivingEntity wearer) {
        if (wearer.level().isClientSide()) return super.get(wearer);
        ItemStack bag = wearer.getAttached(BACK);
        return bag == null ? ItemStack.EMPTY : bag;
    }

    @Override
    protected void keep(LivingEntity wearer, ItemStack bag) {
        if (wearer.level().isClientSide()) super.keep(wearer, bag);
        else if (bag.isEmpty()) wearer.removeAttached(BACK);
        else wearer.setAttached(BACK, bag);
    }
}
//?}
