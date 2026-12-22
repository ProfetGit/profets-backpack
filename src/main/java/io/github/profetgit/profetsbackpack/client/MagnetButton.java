package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.MagnetPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The magnet's on/off switch: a small raised button, its magnet red when on and grey when off. */
final class MagnetButton extends AbstractButton {
    static final int SIZE = 18;
    private static final Identifier FACE = ProfetsBackpack.id("container/magnet_button");
    private static final Identifier FACE_HIGHLIGHTED = ProfetsBackpack.id("container/magnet_button_highlighted");
    private static final Identifier ON = ProfetsBackpack.id("container/magnet_on");
    private static final Identifier OFF = ProfetsBackpack.id("container/magnet_off");
    private boolean on;

    MagnetButton() {
        super(0, 0, SIZE, SIZE, Component.empty());
        show(true);
    }

    void show(boolean magnetOn) {
        if (magnetOn == on && !getMessage().getString().isEmpty()) return;
        on = magnetOn;
        setMessage(Component.translatable("gui.profets_backpack.magnet_" + (on ? "on" : "off")));
        setTooltip(Tooltip.create(Component.empty().append(getMessage()).append("\n")
            .append(Component.translatable("gui.profets_backpack.magnet_" + (on ? "on" : "off") + "_tip").withStyle(net.minecraft.ChatFormatting.GRAY))));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        ClientPlayNetworking.send(new MagnetPayload());
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        Gui.sprite(graphics, isHighlighted() ? FACE_HIGHLIGHTED : FACE, getX(), getY(), SIZE, SIZE);
        Gui.sprite(graphics, on ? ON : OFF, getX() + 1, getY() + 1, 16, 16);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
