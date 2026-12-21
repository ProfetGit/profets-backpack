package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import io.github.profetgit.profetsbackpack.bag.MagnetPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The chest screen of one, three or six rows, with a tab on the right: the lantern slot, then the gadget slots and the magnet switch. */
final class BagScreen extends AbstractContainerScreen<BagMenu> {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int BUTTON_W = 24, BUTTON_H = 16;
    private final int rows;
    private Button magnet;

    BagScreen(BagMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 114 + menu.getRowCount() * 18);
        this.rows = menu.getRowCount();
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        magnet = addRenderableWidget(Button.builder(Component.empty(), b -> ClientPlayNetworking.send(new MagnetPayload()))
            .bounds(0, 0, BUTTON_W, BUTTON_H).tooltip(Component.translatable("gui.profets_backpack.magnet_tip")).build());
        magnet.setVisible(false);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        magnet.setVisible(false);
        for (int i = 0; i < menu.gadgetSlots(); i++) {
            if (menu.getSlot(menu.gadgetIndex() + i).getItem().is(Gadgets.MAGNET)) {
                magnet.setVisible(true);
                magnet.setPosition(leftPos + BagMenu.GADGET_X + 21, topPos + BagMenu.GADGET_Y + i * BagMenu.GADGET_STEP + 1);
                magnet.setMessage(Component.translatable(menu.magnetOn() ? "gui.profets_backpack.magnet_on" : "gui.profets_backpack.magnet_off"));
            }
        }
    }

    private static void panel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, 0xFF000000);
        graphics.fill(x, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 2, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC6C6C6);
    }

    private static void slot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, this.imageWidth, rows * 18 + 17, 256, 256);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y + rows * 18 + 17, 0.0F, 126.0F, this.imageWidth, 96, 256, 256);
        // the lantern tab: a vanilla-looking panel with a slot, hooked onto the right edge
        int tx = x + 174, ty = y + BagMenu.LANTERN_Y - 8;
        panel(graphics, tx, ty, 30, 34);
        slot(graphics, x + BagMenu.LANTERN_X - 1, y + BagMenu.LANTERN_Y - 1);
        // below it the gadget tab: one slot per gadget, the magnet switch goes beside its slot
        int n = menu.gadgetSlots();
        panel(graphics, tx, ty + 36, 54, 8 + n * BagMenu.GADGET_STEP);
        for (int i = 0; i < n; i++) slot(graphics, x + BagMenu.GADGET_X - 1, y + BagMenu.GADGET_Y - 1 + i * BagMenu.GADGET_STEP);
    }
}
