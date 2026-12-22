package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.FilterPayload;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** One place of the magnet's or the void gadget's list: it shows an item without holding one. The tenth of the magnet's is the
 * switch between "only these" and "all but these". */
final class ListButton extends AbstractButton {
    static final int SIZE = 18;
    private static final Identifier FACE = ProfetsBackpack.id("container/magnet_button"), FACE_HIGHLIGHTED = ProfetsBackpack.id("container/magnet_button_highlighted");
    private static final Identifier ONLY = Identifier.withDefaultNamespace("container/beacon/confirm"), EXCEPT = Identifier.withDefaultNamespace("container/beacon/cancel");
    final boolean ofMagnet;
    final int index;
    private final BagMenu menu;
    private ItemStack shown = ItemStack.EMPTY;
    private boolean except;
    private boolean told;
    /** The first empty place shows whose list this is. */
    private boolean first;

    ListButton(BagMenu menu, boolean ofMagnet, int index) {
        super(0, 0, SIZE, SIZE, Component.translatable("gui.profets_backpack.list." + (ofMagnet ? "magnet" : "void")));
        this.menu = menu;
        this.ofMagnet = ofMagnet;
        this.index = index;
    }

    boolean isMode() {
        return index == 9;
    }

    void refresh() {
        ItemStack gadget = menu.gadget(ofMagnet ? Gadgets.MAGNET : Gadgets.VOID);
        setVisible(!gadget.isEmpty());
        boolean exceptNow = gadget.has(Bags.EXCEPT);
        ItemStack now = ItemStack.EMPTY;
        if (!isMode()) {
            NonNullList<ItemStack> list = NonNullList.withSize(9, ItemStack.EMPTY);
            gadget.getOrDefault(Bags.FILTER, ItemContainerContents.EMPTY).copyInto(list);
            now = list.get(index);
            first = now.isEmpty() && list.subList(0, index).stream().noneMatch(ItemStack::isEmpty);
        }
        if (told && exceptNow == except && ItemStack.matches(now, shown)) return;
        told = true;
        except = exceptNow;
        shown = now;
        MutableComponent text;
        if (isMode()) {
            text = Component.translatable("gui.profets_backpack.mode_" + (except ? "except" : "only"));
            text.append("\n").append(Component.translatable("gui.profets_backpack.mode_tip").withStyle(ChatFormatting.GRAY));
        } else {
            text = Component.empty().append(shown.isEmpty() ? getMessage() : shown.getHoverName());
            text.append("\n").append(Component.translatable("gui.profets_backpack.list." + (!ofMagnet ? "void_tip" : except ? "magnet_except" : "magnet_only")).withStyle(ChatFormatting.GRAY));
            text.append("\n").append(Component.translatable("gui.profets_backpack.list." + (shown.isEmpty() ? "set" : "clear")).withStyle(ChatFormatting.DARK_GRAY));
        }
        setTooltip(Tooltip.create(text));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        ClientPlayNetworking.send(new FilterPayload(ofMagnet, index));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        if (isMode()) {
            Gui.sprite(graphics, isHighlighted() ? FACE_HIGHLIGHTED : FACE, getX(), getY(), SIZE, SIZE);
            Gui.sprite(graphics, except ? EXCEPT : ONLY, getX(), getY(), SIZE, SIZE);
            return;
        }
        Gui.slot(graphics, getX() + 1, getY() + 1);
        if (!shown.isEmpty()) graphics.item(shown, getX() + 1, getY() + 1);
        else if (first) Gui.sprite(graphics, ProfetsBackpack.id("container/slot/" + (ofMagnet ? "magnet" : "void")), getX() + 1, getY() + 1, 16, 16);
        if (isHighlighted()) graphics.fill(getX() + 1, getY() + 1, getX() + 17, getY() + 17, 0x80FFFFFF);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
