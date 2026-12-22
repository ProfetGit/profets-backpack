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
//? if >=1.21 {
        sprite(graphics, SIDE_TAB, x, y, width, height);
//?} else {
/*        // 16 x 16 with a border of 4 that keeps its size
        int[] from = {0, 4, 12, 16}, across = {0, 4, width - 4, width}, down = {0, 4, height - 4, height};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            graphics.blit(file(SIDE_TAB), x + across[i], y + down[j], across[i + 1] - across[i], down[j + 1] - down[j], from[i], from[j],
                from[i + 1] - from[i], from[j + 1] - from[j], 16, 16);
        }
*///?}
    }

//? if <1.21 {
/*    private static Identifier file(Identifier sprite) {
        return new Identifier(sprite.getNamespace(), "textures/gui/sprites/" + sprite.getPath() + ".png");
    }

*///?}
    static void sprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
//? if >=1.21 {
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
//?} else {
/*        // no sprites yet: the game's own come off its sheets, ours are files
        if (sprite.equals(SLOT)) graphics.blit(new Identifier("textures/gui/container/generic_54.png"), x, y, 7, 17, 18, 18);
        else if (sprite.getPath().endsWith("beacon/confirm")) graphics.blit(new Identifier("textures/gui/container/beacon.png"), x, y, 90, 220, width, height);
        else if (sprite.getPath().endsWith("beacon/cancel")) graphics.blit(new Identifier("textures/gui/container/beacon.png"), x, y, 112, 220, width, height);
        else graphics.blit(file(sprite), x, y, 0.0F, 0.0F, width, height, width, height);
*///?}
    }

    /** One screen pixel per letter pixel less than normal, so the letters stay sharp at every GUI scale. */
    public static void smallCount(GuiGraphicsExtractor graphics, Minecraft minecraft, String count, int x, int y) {
        int gui = minecraft.getWindow().getGuiScale();
        float scale = gui < 2 ? 1.0F : (gui - 1.0F) / gui;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 17, y + 17);
        graphics.pose().scale(scale, scale);
        graphics.text(minecraft.font, count, -minecraft.font.width(count), -8, -1, true);
        graphics.pose().popMatrix();
    }
}
