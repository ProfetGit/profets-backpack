package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.BackSlot;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The creative inventory may only write vanilla's slots 1 to 45: let the back slot through as well. Not a ModifyConstant: Trinkets has one on the same number, and two of those crash. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow public ServerPlayer player;

    @ModifyExpressionValue(method = "handleSetCreativeModeSlot", at = @At(value = "CONSTANT", args = "intValue=45"))
    private int profets_backpack$allowBackSlot(int last, @Local(argsOnly = true) ServerboundSetCreativeModeSlotPacket packet) {
        BackSlot back = BackSlot.of(player.inventoryMenu);
        return back != null && packet.slotNum() == back.index && (packet.itemStack().isEmpty() || back.mayPlace(packet.itemStack()))
            ? Math.max(last, back.index) : last;
    }
}
