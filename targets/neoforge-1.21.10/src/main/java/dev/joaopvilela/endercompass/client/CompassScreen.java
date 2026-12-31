package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.component.AnchorData;
import dev.joaopvilela.endercompass.component.CompassMemory;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Two vanilla-style screens over the same menu.
 * Destinations (right-click): one row per destination, five per page.
 * Fuel (Shift + right-click): a 176x166 container panel with the three fuel slots around the Compass.
 */
public final class CompassScreen extends AbstractContainerScreen<CompassMenu> {
    // Design tokens measured from vanilla menus.
    private static final int TEXT = 0xFFE0E0E0, MUTED = 0xFFA0A0A0, YELLOW = 0xFFFFFF55, RED = 0xFFFF5555, WHITE = 0xFFFFFFFF;
    private static final int LABEL = 0x404040;
    private static final int INFO_LINE = 0xFF464646, INFO_FILL = 0xFF121112;
    private static final int PANEL = 0xFFC6C6C6, PANEL_LIGHT = 0xFFFFFFFF, PANEL_SHADOW = 0xFF555555, OUTLINE = 0xFF000000;
    private static final int SLOT_FILL = 0xFF8B8B8B, SLOT_DARK = 0xFF373737, ARROW = 0xFF8B8B8B;
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");

    // Destinations layout, in GUI pixels relative to leftPos/topPos.
    private static final int PAGE_SIZE = 5, ROW_H = 20, ROW_PITCH = 22, GAP = 2;
    private static final int ARROW_W = 20, INFO_W = 170, GO_W = 34, TP_W = 64, X_W = 20;
    private static final int ROW_W = ARROW_W * 2 + INFO_W + GO_W + TP_W + X_W + GAP * 5;
    private static final int INFO_X = (ARROW_W + GAP) * 2;
    private static final int ACTIVE_Y = 13, DURABILITY_Y = 26, LIST_Y = 44;
    private static final int PAGER_Y = LIST_Y + PAGE_SIZE * ROW_PITCH + 10, PAGE_LABEL_Y = PAGER_Y + 26, HINT_Y = PAGE_LABEL_Y + 14;
    private static final int LIST_H = HINT_Y + 10;

    // Fuel layout, in GUI pixels relative to leftPos/topPos (slots themselves live in CompassMenu).
    private static final int COMPASS_X = 75, COMPASS_Y = 18;

    private static final int TELEPORT_ID_BASE = 500, REMOVE_ID_BASE = 100, UP_ID_BASE = 600, DOWN_ID_BASE = 700;

    private record Entry(boolean death, int anchor) {}

    private final List<AbstractWidget> dynamic = new ArrayList<>();
    private int page;
    private String lastSignature = "";

    public CompassScreen(CompassMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = menu.management() ? 176 : ROW_W;
        imageHeight = menu.management() ? 166 : LIST_H;
        if (menu.management()) {
            titleLabelX = 8; titleLabelY = 6;
            inventoryLabelX = 8; inventoryLabelY = imageHeight - 94;
        }
    }

    // ---------------------------------------------------------------- state

    private int infoWidth() { return Math.max(100, Math.min(INFO_W, width - 8 - (ROW_W - INFO_W))); }
    private int rowWidth() { return ROW_W - INFO_W + infoWidth(); }
    private int rowLeft() { return (width - rowWidth()) / 2; }
    private int goX() { return INFO_X + infoWidth() + GAP; }
    private int tpX() { return goX() + GO_W + GAP; }
    private int removeX() { return tpX() + TP_W + GAP; }
    private boolean compactStock() { return rowLeft() < 26; }

    private CompassMemory memory() { return menu.memory(); }
    private boolean deathVisible() { return menu.lastDeath().isPresent(); }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        if (deathVisible()) list.add(new Entry(true, -1));
        CompassMemory memory = memory();
        if (memory != null) for (int i = 0; i < memory.anchors().size(); i++) list.add(new Entry(false, i));
        return list;
    }

    private int pages() { return Math.max(1, (entries().size() + PAGE_SIZE - 1) / PAGE_SIZE); }

    private boolean trackingDeath() {
        var tracker = menu.stack().get(DataComponents.LODESTONE_TRACKER);
        return tracker != null && menu.lastDeath().isPresent() && tracker.target().equals(menu.lastDeath());
    }

    private boolean isActive(AnchorData anchor) {
        CompassMemory memory = memory();
        return memory != null && memory.activeAnchor().filter(anchor.id()::equals).isPresent();
    }

    private boolean onCooldown() {
        return minecraft != null && minecraft.player != null && minecraft.player.getCooldowns().isOnCooldown(menu.stack());
    }

    /** Everything that changes which buttons exist or whether they are enabled. */
    private String signature() {
        CompassMemory memory = memory();
        if (memory == null) return "empty";
        ItemStack stack = menu.stack();
        StringBuilder sb = new StringBuilder().append(page).append('|').append(deathVisible()).append(trackingDeath())
                .append('|').append(memory.pearls()).append(',').append(memory.chorus())
                .append('|').append(stack.getDamageValue()).append(onCooldown())
                .append('|').append(memory.activeAnchor().map(Object::toString).orElse("-"));
        for (AnchorData a : memory.anchors()) sb.append('|').append(a.id()).append(a.status()).append(a.knownCharges());
        return sb.toString();
    }

    private static boolean noSignal(AnchorData anchor) {
        return anchor.status() == AnchorData.Status.NO_SIGNAL || anchor.status() == AnchorData.Status.DIMENSION_UNAVAILABLE;
    }

    private boolean isCrossDimension(ResourceLocation target) {
        return minecraft != null && minecraft.level != null && !minecraft.level.dimension().location().equals(target);
    }

    /** Mirrors the checks in TeleportChannelService.start so the button is disabled before the click fails. */
    private Component teleportBlocker(ResourceLocation target, AnchorData anchor) {
        if (anchor != null && anchor.status() == AnchorData.Status.DIMENSION_UNAVAILABLE)
            return Component.translatable("status.endercompass.dimension_unavailable");
        if (anchor != null && noSignal(anchor)) return Component.translatable("status.endercompass.signal_lost");
        if (anchor != null && anchor.type() == AnchorData.Type.RESPAWN_ANCHOR && anchor.knownCharges() == 0)
            return Component.translatable("status.endercompass.uncharged");
        CompassMemory memory = memory();
        boolean cross = isCrossDimension(target);
        if (memory.pearls() < 1) return Component.translatable("gui.endercompass.need_pearl");
        if (cross && memory.chorus() < 8) return Component.translatable("gui.endercompass.need_chorus", memory.chorus());
        ItemStack stack = menu.stack();
        if (stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < (cross ? 4 : 1))
            return Component.translatable("message.endercompass.durability_missing");
        if (onCooldown()) return Component.translatable("message.endercompass.cooldown");
        return null;
    }

    // ---------------------------------------------------------------- widgets

    @Override protected void init() {
        super.init();
        page = Math.min(page, pages() - 1);
        rebuild();
        lastSignature = signature();
    }

    @Override protected void containerTick() {
        super.containerTick();
        String current = signature();
        if (!current.equals(lastSignature)) {
            page = Math.min(page, pages() - 1);
            rebuild();
            lastSignature = signature();
        }
    }

    private void rebuild() {
        dynamic.forEach(this::removeWidget);
        dynamic.clear();
        if (menu.management()) {
            int width = 200;
            add(Button.builder(Component.translatable("gui.endercompass.back"), b -> click(CompassMenu.BUTTON_SHOW_DESTINATIONS))
                    .bounds(leftPos + (imageWidth - width) / 2, topPos + imageHeight + 8, width, 20).build());
            return;
        }
        CompassMemory memory = memory();
        if (memory == null) return;
        List<Entry> entries = entries();
        if (entries.isEmpty()) return;

        int first = page * PAGE_SIZE;
        for (int visual = 0; visual < PAGE_SIZE && first + visual < entries.size(); visual++) {
            Entry entry = entries.get(first + visual);
            int y = topPos + LIST_Y + visual * ROW_PITCH;
            if (entry.death()) {
                GlobalPos death = menu.lastDeath().get();
                Component blocker = teleportBlocker(death.dimension().location(), null);
                addButton(goLabel(trackingDeath()), goX(), y, GO_W, CompassMenu.BUTTON_TRACK_DEATH, true, null);
                addButton(Component.translatable("gui.endercompass.teleport_short"), tpX(), y, TP_W, CompassMenu.BUTTON_TELEPORT_DEATH, blocker == null, blocker);
                addButton(Component.literal("×"), removeX(), y, X_W, CompassMenu.BUTTON_CLEAR_DEATH, true, Component.translatable("gui.endercompass.delete"));
            } else {
                int index = entry.anchor();
                AnchorData anchor = memory.anchors().get(index);
                Component blocker = teleportBlocker(anchor.dimension(), anchor);
                addButton(Component.literal("↑"), 0, y, ARROW_W, UP_ID_BASE + index, index > 0, null);
                addButton(Component.literal("↓"), ARROW_W + GAP, y, ARROW_W, DOWN_ID_BASE + index, index < memory.anchors().size() - 1, null);
                addButton(goLabel(isActive(anchor)), goX(), y, GO_W, index, true, null);
                addButton(Component.translatable("gui.endercompass.teleport_short"), tpX(), y, TP_W, TELEPORT_ID_BASE + index, blocker == null, blocker);
                addButton(Component.literal("×"), removeX(), y, X_W, REMOVE_ID_BASE + index, true, Component.translatable("gui.endercompass.delete"));
            }
        }

        int pagerX = rowLeft() + (rowWidth() - 200) / 2;
        Button previous = Button.builder(Component.translatable("gui.endercompass.previous"), b -> turn(-1))
                .bounds(pagerX, topPos + PAGER_Y, 95, 20).build();
        Button next = Button.builder(Component.translatable("gui.endercompass.next"), b -> turn(1))
                .bounds(pagerX + 105, topPos + PAGER_Y, 95, 20).build();
        previous.active = page > 0;
        next.active = page < pages() - 1;
        add(previous); add(next);
    }

    private static Component goLabel(boolean current) {
        Component label = Component.translatable("gui.endercompass.go");
        return current ? label.copy().withColor(YELLOW) : label;
    }

    private void addButton(Component label, int x, int y, int width, int id, boolean active, Component tooltip) {
        Button.Builder builder = Button.builder(label, b -> click(id)).bounds(rowLeft() + x, y, width, ROW_H);
        if (tooltip != null) builder.tooltip(Tooltip.create(tooltip));
        Button button = builder.build();
        button.active = active;
        add(button);
    }

    private void add(AbstractWidget widget) { dynamic.add(widget); addRenderableWidget(widget); }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void turn(int delta) {
        int next = Math.clamp(page + delta, 0, pages() - 1);
        if (next != page) { page = next; rebuild(); lastSignature = signature(); }
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!menu.management() && scrollY != 0) { turn(scrollY > 0 ? -1 : 1); return true; }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ---------------------------------------------------------------- drawing

    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        if (menu.management()) renderFuel(g); else renderDestinations(g);
    }

    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Fuel screen uses the vanilla container labels; the destinations screen draws its own header.
        if (menu.management()) super.renderLabels(g, mouseX, mouseY);
    }

    private void renderDestinations(GuiGraphics g) {
        int centerX = rowLeft() + rowWidth() / 2;
        g.drawCenteredString(font, title, centerX, topPos, WHITE);
        CompassMemory memory = memory();
        if (memory == null) return;

        Component active = activeName(memory);
        if (active != null) {
            Component label = Component.translatable("gui.endercompass.active").withColor(YELLOW);
            int w = font.width(label) + 4 + font.width(active);
            int x = centerX - w / 2;
            g.drawString(font, label, x, topPos + ACTIVE_Y, YELLOW);
            g.drawString(font, active, x + font.width(label) + 4, topPos + ACTIVE_Y, WHITE);
        }
        ItemStack stack = menu.stack();
        if (stack.isDamageableItem()) {
            Component durability = Component.translatable("gui.endercompass.durability",
                    stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage());
            if (compactStock()) {
                g.drawString(font, durability, rowLeft() + rowWidth() - font.width(durability) - 2, topPos + DURABILITY_Y, MUTED);
            } else {
                g.drawCenteredString(font, durability, centerX, topPos + DURABILITY_Y, MUTED);
            }
        }

        if (compactStock()) {
            int stockX = rowLeft() + 2, stockY = topPos + 24;
            renderCounted(g, new ItemStack(Items.ENDER_PEARL), memory.pearls(), stockX, stockY);
            renderCounted(g, new ItemStack(Items.CHORUS_FRUIT), memory.chorus(), stockX + 22, stockY);
            if (menu.hasEchoCompass()) g.renderFakeItem(new ItemStack(Items.RECOVERY_COMPASS), stockX + 44, stockY);
        } else {
            renderStock(g, memory, rowLeft() - 26, topPos + LIST_Y);
        }

        List<Entry> entries = entries();
        if (entries.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("message.endercompass.no_destinations"), centerX, topPos + LIST_Y + 20, TEXT);
            g.drawCenteredString(font, Component.translatable("tooltip.endercompass.empty"), centerX, topPos + LIST_Y + 34, MUTED);
            g.drawCenteredString(font, Component.translatable("gui.endercompass.fuel_hint"), centerX, topPos + HINT_Y, MUTED);
            return;
        }
        int first = page * PAGE_SIZE;
        for (int visual = 0; visual < PAGE_SIZE && first + visual < entries.size(); visual++) {
            renderRow(g, entries.get(first + visual), topPos + LIST_Y + visual * ROW_PITCH, memory);
        }
        g.drawCenteredString(font, Component.translatable("gui.endercompass.page", page + 1, pages()), centerX, topPos + PAGE_LABEL_Y, MUTED);
        g.drawCenteredString(font, Component.translatable("gui.endercompass.fuel_hint"), centerX, topPos + HINT_Y, MUTED);
    }

    private Component activeName(CompassMemory memory) {
        if (trackingDeath()) return Component.translatable("gui.endercompass.last_death");
        return memory.activeAnchor().flatMap(id -> memory.anchors().stream().filter(a -> a.id().equals(id)).findFirst())
                .map(a -> (Component) Component.literal(a.name())).orElse(null);
    }

    /** Stock read from the Compass's own fuel slots, shown like inventory items. */
    private void renderStock(GuiGraphics g, CompassMemory memory, int x, int y) {
        renderCounted(g, new ItemStack(Items.ENDER_PEARL), memory.pearls(), x, y + 2);
        renderCounted(g, new ItemStack(Items.CHORUS_FRUIT), memory.chorus(), x, y + 2 + ROW_PITCH);
        if (menu.hasEchoCompass()) g.renderFakeItem(new ItemStack(Items.RECOVERY_COMPASS), x, y + 2 + ROW_PITCH * 2);
    }

    private void renderCounted(GuiGraphics g, ItemStack stack, int count, int x, int y) {
        if (count <= 0) { ghost(g, stack, x, y); return; }
        g.renderFakeItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y, Integer.toString(count));
    }

    private void renderRow(GuiGraphics g, Entry entry, int y, CompassMemory memory) {
        int x = rowLeft() + INFO_X;
        g.fill(x, y, x + infoWidth(), y + ROW_H, INFO_LINE);
        g.fill(x + 1, y + 1, x + infoWidth() - 1, y + ROW_H - 1, INFO_FILL);

        String name; int nameColor; String right; int rightColor = TEXT;
        ResourceLocation dimension; BlockPos pos; boolean showCost = true;
        if (entry.death()) {
            GlobalPos death = menu.lastDeath().get();
            g.renderFakeItem(new ItemStack(Items.RECOVERY_COMPASS), x + 2, y + 2);
            name = Component.translatable("gui.endercompass.last_death").getString();
            nameColor = RED;
            dimension = death.dimension().location(); pos = death.pos();
            right = distanceOrDimension(dimension, pos);
        } else {
            AnchorData anchor = memory.anchors().get(entry.anchor());
            g.renderFakeItem(bannerItem(anchor.bannerColor()), x + 2, y + 2);
            name = anchor.name();
            dimension = anchor.dimension(); pos = anchor.pos();
            if (noSignal(anchor)) {
                nameColor = MUTED; showCost = false; rightColor = RED;
                right = Component.translatable(anchor.status() == AnchorData.Status.DIMENSION_UNAVAILABLE
                        ? "status.endercompass.dimension_unavailable" : "status.endercompass.signal_lost").getString();
            } else {
                nameColor = isActive(anchor) ? YELLOW : TEXT;
                right = anchor.type() == AnchorData.Type.RESPAWN_ANCHOR
                        ? (anchor.knownCharges() < 0 ? "?" : Integer.toString(anchor.knownCharges())) + "/4"
                        : distanceOrDimension(dimension, pos);
            }
        }

        // Right to left: status or distance, then the cost with full-size item icons.
        int cursor = x + infoWidth() - 5;
        int maxRight = Math.max(20, infoWidth() - (showCost ? 82 : 44));
        if (font.width(right) > maxRight) right = font.plainSubstrByWidth(right, Math.max(0, maxRight - font.width("..."))) + "...";
        cursor -= font.width(right);
        g.drawString(font, right, cursor, y + 6, rightColor);
        cursor -= 6;
        if (showCost) {
            if (isCrossDimension(dimension)) {
                cursor = drawCost(g, Items.CHORUS_FRUIT, 8, memory.chorus() >= 8, cursor, y) - 3;
            }
            cursor = drawCost(g, Items.ENDER_PEARL, 1, memory.pearls() >= 1, cursor, y);
        }
        int nameX = x + 20;
        int available = cursor - 4 - nameX;
        String shown = font.width(name) > available ? font.plainSubstrByWidth(name, Math.max(0, available - font.width("..."))) + "..." : name;
        if (available >= font.width("...")) g.drawString(font, shown, nameX, y + 6, nameColor);
    }

    /** Draws "icon amount" ending at {@code right}; returns the new left edge. */
    private int drawCost(GuiGraphics g, Item item, int amount, boolean enough, int right, int y) {
        String text = Integer.toString(amount);
        int textX = right - font.width(text);
        g.drawString(font, text, textX, y + 6, enough ? TEXT : RED);
        int iconX = textX - 17;
        g.renderFakeItem(new ItemStack(item), iconX, y + 2);
        return iconX;
    }

    private String distanceOrDimension(ResourceLocation dimension, BlockPos pos) {
        if (isCrossDimension(dimension) || minecraft == null || minecraft.player == null) return dimensionName(dimension);
        return Math.round(Math.sqrt(minecraft.player.blockPosition().distSqr(pos))) + "m";
    }

    private static ItemStack bannerItem(int colorId) {
        ResourceLocation bannerId = ResourceLocation.withDefaultNamespace(DyeColor.byId(colorId).getName() + "_banner");
        return new ItemStack(BuiltInRegistries.ITEM.getValue(bannerId));
    }

    private void renderFuel(GuiGraphics g) {
        int x = leftPos, y = topPos;
        panel(g, x, y, imageWidth, imageHeight);

        // The Compass itself sits in a large slot; its durability bar comes from the item decorations.
        bigSlot(g, x + COMPASS_X, y + COMPASS_Y);
        g.renderFakeItem(menu.stack(), x + COMPASS_X + 5, y + COMPASS_Y + 5);
        g.renderItemDecorations(font, menu.stack(), x + COMPASS_X + 5, y + COMPASS_Y + 5, "");

        Slot pearl = menu.getSlot(0), chorus = menu.getSlot(1);
        arrow(g, x + pearl.x + 21, y + pearl.y + 4, 20, true);
        arrow(g, x + chorus.x - 23, y + chorus.y + 4, 20, false);

        for (Slot slot : menu.slots) {
            if (slot.isActive()) g.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
        placeholder(g, 0, Items.ENDER_PEARL);
        placeholder(g, 1, Items.CHORUS_FRUIT);
        placeholder(g, 2, Items.RECOVERY_COMPASS);
    }

    private void placeholder(GuiGraphics g, int index, Item expected) {
        Slot slot = menu.getSlot(index);
        if (!slot.hasItem()) ghost(g, new ItemStack(expected), leftPos + slot.x, topPos + slot.y);
    }

    private void ghost(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderFakeItem(stack, x, y);
        g.fill(x, y, x + 16, y + 16, 0xB38B8B8B);
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, OUTLINE);
        g.fill(x, y + 1, x + w, y + h - 1, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        g.fill(x + 1, y + 1, x + w - 3, y + 3, PANEL_LIGHT);
        g.fill(x + 1, y + 1, x + 3, y + h - 3, PANEL_LIGHT);
        g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, PANEL_SHADOW);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, PANEL_SHADOW);
    }

    private static void bigSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 26, y + 26, SLOT_FILL);
        g.fill(x, y, x + 25, y + 1, SLOT_DARK);
        g.fill(x, y, x + 1, y + 25, SLOT_DARK);
        g.fill(x + 1, y + 25, x + 26, y + 26, PANEL_LIGHT);
        g.fill(x + 25, y + 1, x + 26, y + 26, PANEL_LIGHT);
    }

    /** Furnace-style arrow pointing at the Compass. */
    private static void arrow(GuiGraphics g, int x, int y, int w, boolean right) {
        if (right) {
            g.fill(x, y + 3, x + w - 5, y + 7, ARROW);
            for (int i = 0; i < 5; i++) g.fill(x + w - 5 + i, y + i, x + w - 4 + i, y + 10 - i, ARROW);
        } else {
            g.fill(x + 5, y + 3, x + w, y + 7, ARROW);
            for (int i = 0; i < 5; i++) g.fill(x + 4 - i, y + i, x + 5 - i, y + 10 - i, ARROW);
        }
    }

    // ---------------------------------------------------------------- channel

    private final PortalFx portal = new PortalFx();
    private boolean channeling() { return menu.channelTotal() > 0; }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        return channeling() || super.mouseClicked(event, doubleClick);
    }
    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (!channeling()) super.renderBackground(g, mouseX, mouseY, partial);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (channeling()) { portal.draw(g::fill, width, height, menu.channelLeft(), menu.channelTotal()); return; }
        super.render(g, mouseX, mouseY, partialTick);
        if (menu.management()) renderFuelTooltips(g, mouseX, mouseY);
        else renderRowTooltip(g, mouseX, mouseY);
    }

    private void renderFuelTooltips(GuiGraphics g, int mouseX, int mouseY) {
        if (hoveredSlot == null || hoveredSlot.hasItem()) return;
        int index = menu.slots.indexOf(hoveredSlot);
        if (index < 0 || index >= CompassMenu.INTERNAL_SLOTS) return;
        Item item = index == 0 ? Items.ENDER_PEARL : index == 1 ? Items.CHORUS_FRUIT : Items.RECOVERY_COMPASS;
        g.setTooltipForNextFrame(font, List.of(new ItemStack(item).getHoverName(),
                Component.translatable("gui.endercompass.slot_limit", hoveredSlot.getMaxStackSize()).withColor(MUTED)), java.util.Optional.empty(), mouseX, mouseY);
    }

    /** Coordinates and dimension live in the row tooltip so the row stays on one line. */
    private void renderRowTooltip(GuiGraphics g, int mouseX, int mouseY) {
        CompassMemory memory = memory();
        if (memory == null) return;
        int relX = mouseX - rowLeft() - INFO_X, relY = mouseY - topPos - LIST_Y;
        if (relX < 0 || relX >= infoWidth() || relY < 0 || relY % ROW_PITCH >= ROW_H) return;
        List<Entry> entries = entries();
        int index = page * PAGE_SIZE + relY / ROW_PITCH;
        if (relY / ROW_PITCH >= PAGE_SIZE || index >= entries.size()) return;
        Entry entry = entries.get(index);
        List<Component> lines = new ArrayList<>();
        if (entry.death()) {
            GlobalPos death = menu.lastDeath().get();
            lines.add(Component.translatable("gui.endercompass.last_death").withColor(RED));
            lines.add(Component.literal(dimensionName(death.dimension().location()) + ": " + coordinates(death.pos())).withColor(MUTED));
        } else {
            AnchorData anchor = memory.anchors().get(entry.anchor());
            lines.add(Component.literal(anchor.name()));
            lines.add(Component.literal(dimensionName(anchor.dimension()) + ": " + coordinates(anchor.pos())).withColor(MUTED));
            lines.add(Component.translatable(anchor.type() == AnchorData.Type.LODESTONE
                    ? "anchor.endercompass.lodestone" : "anchor.endercompass.respawn_anchor").withColor(MUTED));
        }
        g.setTooltipForNextFrame(font, lines, java.util.Optional.empty(), mouseX, mouseY);
    }

    private String dimensionName(ResourceLocation dimension) {
        return switch (dimension.getPath()) {
            case "overworld" -> Component.translatable("dimension.endercompass.overworld").getString();
            case "the_nether" -> Component.translatable("dimension.endercompass.nether").getString();
            case "the_end" -> Component.translatable("dimension.endercompass.the_end").getString();
            default -> dimension.getPath();
        };
    }

    private static String coordinates(BlockPos pos) { return pos.getX() + ", " + pos.getY() + ", " + pos.getZ(); }
}
