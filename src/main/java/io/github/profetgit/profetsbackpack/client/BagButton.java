package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.bag.BagButtonPayload;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The back slot on the survival inventory screen: shows the worn bag, opens it, takes it off, or puts the cursor bag on. */
final class BagButton extends AbstractButton {
    private final ImageButton anchor;
    private int state = -1;

    private BagButton(ImageButton anchor) {
        super(anchor.getX() + 40, anchor.getY(), 18, 18, Component.translatable("gui.profets_backpack.back_slot"));
        this.anchor = anchor;
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen)) return;
            for (GuiEventListener widget : Screens.getWidgets(screen)) {
                if (widget instanceof ImageButton anchor) {
                    Screens.getWidgets(screen).add(new BagButton(anchor));
                    return;
                }
            }
        });
    }

    private int stateNow() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        if (!Bags.worn(mc.player).isEmpty()) return 1;
        return Bags.isBag(mc.player.containerMenu.getCarried()) ? 2 : 0;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        ClientPlayNetworking.send(new BagButtonPayload(input.hasShiftDown() ? BagButtonPayload.SHIFT_CLICK : BagButtonPayload.CLICK));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        setX(anchor.getX() + 40);
        setY(anchor.getY());
        int now = stateNow();
        if (now != state) {
            state = now;
            String key = now == 1 ? "worn" : now == 2 ? "put_on" : "empty";
            setTooltip(Tooltip.create(Component.translatable("gui.profets_backpack.back_" + key)));
        }
        int x = getX(), y = getY();
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, isHighlighted() ? 0xFFA8A8A8 : 0xFF8B8B8B);
        Minecraft mc = Minecraft.getInstance();
        ItemStack worn = mc.player == null ? ItemStack.EMPTY : Bags.worn(mc.player);
        if (!worn.isEmpty()) graphics.fakeItem(worn, x + 1, y + 1);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
