package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Window parts drawn as sprites, so a port touches one file. Slot positions are the item's corner, like in a menu. */
public final class Gui {
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final Identifier SIDE_TAB = ProfetsBackpack.id("container/side_tab");

    private Gui() {}

    public static void slot(GuiGraphicsExtractor graphics, int x, int y) {
        sprite(graphics, SLOT, x - 1, y - 1, 18, 18);
    }

    static void sideTab(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        sprite(graphics, SIDE_TAB, x, y, width, height);
    }

    static void sprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
    }

    /** One screen pixel per letter pixel less than normal, so the letters stay sharp at every GUI scale. */
    static void smallCount(GuiGraphicsExtractor graphics, Minecraft minecraft, String count, int x, int y) {
        int gui = minecraft.getWindow().getGuiScale();
        float scale = gui < 2 ? 1.0F : (gui - 1.0F) / gui;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 17, y + 17);
        graphics.pose().scale(scale, scale);
        graphics.text(minecraft.font, count, -minecraft.font.width(count), -8, -1, true);
        graphics.pose().popMatrix();
    }
}
