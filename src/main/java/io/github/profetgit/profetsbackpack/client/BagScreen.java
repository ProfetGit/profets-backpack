package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import io.github.profetgit.profetsbackpack.bag.Gadgets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
//? if >=26.4 {
import net.minecraft.client.gui.components.inventory.SlotWidget;
//?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The chest screen of one, three or six rows, with one slim tab on the right: lantern, tool strap, gadgets, magnet switch. */
public final class BagScreen extends AbstractContainerScreen<BagMenu> {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    /** The tab starts under the window's own edge, so it looks hooked on. */
    private static final int TAB_X = 172, TAB_W = 33, PAD = 7, GAP = 4;
    private static final int TAB_Y = BagMenu.LANTERN_Y - 1 - PAD;
    private final int rows;
    private final List<CyclingSlotBackground> ghosts = new ArrayList<>();
    private final CyclingSlotBackground toolGhost;
    private List<Object> ghostKey = List.of();
    private MagnetButton magnet;
    private final List<ListButton> lists = new ArrayList<>();
    private boolean crafting;
    /** The left tab, a mirror of the right one, for what needs more room: crafting grid, magnet list, void list. */
    private static final int LEFT_X = -65, LEFT_W = 69, LEFT_SLOT = -57, BLOCK = 54, SPACE = 6;

//? if >=26.4 {
    public static net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<BagMenu, BagScreen> constructor() {
        return BagScreen::new;
    }
//?}

    public BagScreen(BagMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 114 + menu.getRowCount() * 18);
        this.rows = menu.getRowCount();
        this.toolGhost = new CyclingSlotBackground(menu.toolIndex());
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        magnet = addRenderableWidget(new MagnetButton());
        lists.clear();
        for (int i = 0; i < 10; i++) lists.add(addRenderableWidget(new ListButton(menu, true, i)));
        for (int i = 0; i < 9; i++) lists.add(addRenderableWidget(new ListButton(menu, false, i)));
        layoutSwitch();
        tickGhosts();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        layoutSwitch();
        tickGhosts();
    }

    private boolean holds(Item gadget) {
        for (int i = 0; i < menu.gadgetSlots(); i++) if (menu.getSlot(menu.gadgetIndex() + i).getItem().is(gadget)) return true;
        return false;
    }

    /** The game's own outlines of the tools the strap takes. */
//? if >=26.1 {
    private static final List<Identifier> TOOL_GHOSTS = List.of("pickaxe", "axe", "sword", "shovel", "hoe", "spear").stream()
        .map(id -> Identifier.withDefaultNamespace("container/slot/" + id)).toList();
//?} else {
/*    private static final List<Identifier> TOOL_GHOSTS = List.of("pickaxe", "axe", "sword", "shovel", "hoe").stream()
        .map(id -> Identifier.withDefaultNamespace("item/empty_slot_" + id)).toList();
*///?}

    private int gadgetsEnd() {
        return BagMenu.GADGET_Y - 1 + menu.gadgetSlots() * BagMenu.GADGET_STEP;
    }

    private int tabHeight() {
        return gadgetsEnd() + (magnet.isVisible() ? GAP + MagnetButton.SIZE + 1 + ListButton.SIZE : 0) + PAD - TAB_Y;
    }

    /** Where the blocks of the left tab start: the lists come under the grid when there is one. */
    private int listY(boolean ofMagnet) {
        int y = BagMenu.CRAFT_Y - 1;
        if (menu.crafting()) y = BagMenu.RESULT_Y - 1 + 18 + SPACE;
        return ofMagnet || !holds(Gadgets.MAGNET) ? y : y + BLOCK + SPACE;
    }

    /** 0 when nothing on it is in the bag. */
    private int leftHeight() {
        int end = holds(Gadgets.VOID) ? listY(false) + BLOCK : holds(Gadgets.MAGNET) ? listY(true) + BLOCK : menu.crafting() ? BagMenu.RESULT_Y - 1 + 18 : 0;
        return end == 0 ? 0 : end + PAD - TAB_Y;
    }

    /** Both tabs on the screen, for mods that draw beside the window. */
    public List<Rect2i> tabs() {
        List<Rect2i> tabs = new ArrayList<>();
        tabs.add(new Rect2i(leftPos + TAB_X, topPos + TAB_Y, TAB_W, tabHeight()));
        if (leftHeight() > 0) tabs.add(new Rect2i(leftPos + LEFT_X, topPos + TAB_Y, LEFT_W, leftHeight()));
        return tabs;
    }

    private void layoutSwitch() {
        magnet.setVisible(holds(Gadgets.MAGNET));
        magnet.setPosition(leftPos + BagMenu.GADGET_X - 1, topPos + gadgetsEnd() + GAP);
        magnet.show(menu.magnetOn());
        for (ListButton button : lists) {
            button.refresh();
            if (button.isMode()) button.setPosition(leftPos + BagMenu.GADGET_X - 1, topPos + gadgetsEnd() + GAP + MagnetButton.SIZE + 1);
            else button.setPosition(leftPos + LEFT_SLOT + button.index % 3 * 18, topPos + listY(button.ofMagnet) + button.index / 3 * 18);
        }
        // hidden slots would still catch the clicks meant for the lists: they are only there with the gadget
//? if >=26.4 {
        if (crafting != menu.crafting()) updateSlotWidgets();
//?}
    }

    private List<String> missing() {
        List<String> missing = new ArrayList<>();
        for (String id : Gadgets.IDS) {
            Item gadget = BuiltInRegistries.ITEM.getValue(ProfetsBackpack.id(id));
            if (Gadgets.enabled(gadget) && !holds(gadget)) missing.add(id);
        }
        return missing;
    }

    private List<Integer> empty() {
        List<Integer> empty = new ArrayList<>();
        for (int i = menu.gadgetIndex(); i < menu.gadgetIndex() + menu.gadgetSlots(); i++) if (!menu.getSlot(i).hasItem()) empty.add(i);
        return empty;
    }

    /** The gadgets an empty slot stands for: its own one when there is room for all that are missing, else all of them in turn. */
    private static List<String> standsFor(int nthEmpty, int empties, List<String> missing) {
        if (empties >= missing.size()) return nthEmpty < missing.size() ? List.of(missing.get(nthEmpty)) : List.of();
        List<String> turn = new ArrayList<>(missing);
        Collections.rotate(turn, -nthEmpty);
        return turn;
    }

    private void tickGhosts() {
        toolGhost.tick(TOOL_GHOSTS);
        List<String> missing = missing();
        List<Integer> empty = empty();
        List<Object> key = List.of(missing, empty);
        if (!key.equals(ghostKey)) {
            // all start over together, so they stay in step
            ghostKey = key;
            ghosts.clear();
            for (int index : empty) ghosts.add(new CyclingSlotBackground(index));
        }
        for (int i = 0; i < ghosts.size(); i++) {
            ghosts.get(i).tick(standsFor(i, empty.size(), missing).stream().map(id -> ProfetsBackpack.id("container/slot/" + id)).toList());
        }
    }

//? if >=26.4 {
    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        SlotWidget.TooltipProvider tips = SlotWidget.defaultTooltipWithCustomEmpty(minecraft, BagScreen.this::emptyTip);
        crafting = menu.crafting();
        for (Slot slot : menu.slots) if (slot.isActive()) widgets.add(new CountedSlot(slot, minecraft, imageWidth, leftPos, topPos, tips));
        setSlotWidgets(widgets);
    }

//?} else {
//? if >=1.21 {
/*    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        ItemStack stack = slot.getItem();
        // counts of three and more digits smaller, so they stay inside their slot
        if (stack.getCount() < 100 || isQuickCrafting && quickCraftSlots.contains(slot)) {
            super.extractSlot(graphics, slot, mouseX, mouseY);
            return;
        }
        graphics.item(stack, slot.x, slot.y, slot.x + slot.y * imageWidth);
        graphics.itemDecorations(font, stack, slot.x, slot.y, "");
        Gui.smallCount(graphics, minecraft, String.valueOf(stack.getCount()), slot.x, slot.y);
    }

*///?}
/*    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot == null || hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) return;
        Tooltip tip = emptyTip(hoveredSlot);
        if (tip != null) graphics.setTooltipForNextFrame(font, tip.toCharSequence(minecraft), mouseX, mouseY);
    }

*///?}
//? if <26.1 {
/*    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
//? if <1.21 {
/^        renderBackground(graphics);
^///?}
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
    }

*///?}
    /** Says what the slot is for: the lantern, or each gadget it stands for with what that gadget does. */
    private Tooltip emptyTip(Slot slot) {
        if (slot.index == menu.lanternIndex()) return tip("lantern_slot", List.of("lantern"));
        if (slot.index == menu.toolIndex()) return tip("tool_slot", List.of("tool"));
        int nth = empty().indexOf(slot.index);
        if (nth < 0) return null;
        List<String> missing = missing();
        return tip("gadget_slot", empty().size() >= missing.size() ? standsFor(nth, empty().size(), missing) : missing);
    }

    private static Tooltip tip(String title, List<String> uses) {
        MutableComponent text = Component.translatable("gui.profets_backpack." + title);
        for (String use : uses) text.append("\n").append(Component.translatable("gui.profets_backpack.use." + use).withStyle(ChatFormatting.GRAY));
        return Tooltip.create(text);
    }

    @Override
//? if >=26.4 {
    protected boolean hasClickedOutside(double mx, double my) {
//?} else {
/*    protected boolean hasClickedOutside(double mx, double my, int left, int top) {
*///?}
        boolean onTab = mx >= leftPos + TAB_X && mx < leftPos + TAB_X + TAB_W && my >= topPos + TAB_Y && my < topPos + TAB_Y + tabHeight();
        boolean onLeft = mx >= leftPos + LEFT_X && mx < leftPos && my >= topPos + TAB_Y && my < topPos + TAB_Y + leftHeight();
//? if >=26.4 {
        return super.hasClickedOutside(mx, my) && !onTab && !onLeft;
//?} else {
/*        return super.hasClickedOutside(mx, my, left, top) && !onTab && !onLeft;
*///?}
    }

    @Override
//? if >=26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
        float partial = 0;
        super.extractBackground(graphics);
//?} else {
/*    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
        super.extractBackground(graphics, mouseX, mouseY, partial);
*///?}
        int x = leftPos, y = topPos;
        layoutSwitch();
        if (leftHeight() > 0) Gui.sideTab(graphics, x + LEFT_X, y + TAB_Y, LEFT_W, leftHeight());
        Gui.sideTab(graphics, x + TAB_X, y + TAB_Y, TAB_W, tabHeight());
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, this.imageWidth, rows * 18 + 17, 256, 256);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y + rows * 18 + 17, 0.0F, 126.0F, this.imageWidth, 96, 256, 256);
        Gui.slot(graphics, x + BagMenu.LANTERN_X, y + BagMenu.LANTERN_Y);
        Gui.slot(graphics, x + BagMenu.TOOL_X, y + BagMenu.TOOL_Y);
        ghost(toolGhost, graphics, partial);
        for (int i = 0; i < menu.gadgetSlots(); i++) Gui.slot(graphics, x + BagMenu.GADGET_X, y + BagMenu.GADGET_Y + i * BagMenu.GADGET_STEP);
        if (menu.crafting()) {
            for (int i = 0; i < 9; i++) Gui.slot(graphics, x + BagMenu.CRAFT_X + i % 3 * 18, y + BagMenu.CRAFT_Y + i / 3 * 18);
            Gui.slot(graphics, x + BagMenu.RESULT_X, y + BagMenu.RESULT_Y);
        }
        for (CyclingSlotBackground ghost : ghosts) ghost(ghost, graphics, partial);
    }

    private void ghost(CyclingSlotBackground ghost, GuiGraphicsExtractor graphics, float partial) {
//? if >=26.4 {
        ghost.extractRenderState(menu, graphics, leftPos, topPos);
//?} else {
/*        ghost.extractRenderState(menu, graphics, partial, leftPos, topPos);
*///?}
    }

//? if >=26.4 {
    /** Writes counts of three and more digits smaller, so they stay inside their slot. */
    private static final class CountedSlot extends SlotWidget {
        private boolean overridden;

        CountedSlot(Slot slot, Minecraft minecraft, int width, int left, int top, TooltipProvider tips) {
            super(slot, minecraft, width, left, top, tips);
        }

        @Override
        public void overrideItemToRender(ItemStack stack, String count) {
            overridden = stack != null || count != null;
            super.overrideItemToRender(stack, count);
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int count = slot().getItem().getCount();
            if (overridden || count < 100) {
                super.extractWidgetRenderState(graphics);
                return;
            }
            super.overrideItemToRender(null, "");
            super.extractWidgetRenderState(graphics);
            super.overrideItemToRender(null, null);
            Gui.smallCount(graphics, minecraft, String.valueOf(count), getX() + 1, getY() + 1);
        }
    }
//?}
}
