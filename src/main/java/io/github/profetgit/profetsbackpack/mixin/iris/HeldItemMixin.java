package io.github.profetgit.profetsbackpack.mixin.iris;

import io.github.profetgit.profetsbackpack.client.light.HeldLight;
import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With a shader pack the lantern on your back counts as held in the off hand when it is the brighter one. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.IdMapUniforms$HeldItemSupplier", remap = false)
public abstract class HeldItemMixin {
    @Shadow(remap = false) @Final private InteractionHand hand;
    @Shadow(remap = false) @Final private Object2IntFunction<Object> itemIdMap;
    @Shadow(remap = false) private int intID;
    @Shadow(remap = false) private int lightValue;

    @Inject(method = "update", at = @At("RETURN"), require = 0, remap = false)
    private void profets_backpack$lantern(CallbackInfo ci) {
        if (hand != InteractionHand.OFF_HAND) return;
        ItemStack lantern = HeldLight.lantern();
        if (!(lantern.getItem() instanceof BlockItem item)) return;
        int light = item.getBlock().defaultBlockState().getLightEmission();
        if (light <= lightValue) return;
        lightValue = light;
        Object id = HeldLight.id(lantern);
        if (id != null) intID = itemIdMap.getInt(id);
    }

    @Inject(method = "getLightValue", at = @At("HEAD"), require = 0, remap = false)
    private void profets_backpack$asked(CallbackInfoReturnable<Integer> cir) {
        if (hand == InteractionHand.OFF_HAND) HeldLight.ask();
    }
}
