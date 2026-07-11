package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.component.AnchorData;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Responsive 300px container: centered by vanilla and scrollable at every GUI scale. */
public final class CompassScreen extends AbstractContainerScreen<CompassMenu> {
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int ROW_Y = 22, ROW_H = 28;
    private final List<Button> rowButtons = new ArrayList<>();
    private int scroll;
    private String lastSignature = "";

    public CompassScreen(CompassMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageWidth = 300;
        int total = menu.memory() == null ? 0 : menu.memory().anchors().size() + (menu.hasEchoCompass() && menu.lastDeath().isPresent() ? 1 : 0);
        imageHeight = menu.management() ? 232 : ROW_Y + Math.max(1, Math.min(5, total)) * ROW_H;
        titleLabelX = 0; titleLabelY = 6; inventoryLabelY = -1000;
    }
    private boolean deathVisible() { return menu.hasEchoCompass() && menu.lastDeath().isPresent(); }
    private int visibleRows() { return menu.management() ? 3 : 5; }
    private int entries() { return (menu.memory() == null ? 0 : menu.memory().anchors().size()) + (deathVisible() ? 1 : 0); }
    @Override protected void init() { super.init(); rebuildRows(); lastSignature = signature(); }
    private String signature() {
        if (menu.memory() == null) return "empty";
        return deathVisible() + ":" + menu.memory().anchors().stream().map(a -> a.id().toString()).collect(java.util.stream.Collectors.joining(","));
    }
    @Override protected void containerTick() {
        super.containerTick();
        String current = signature();
        if (!current.equals(lastSignature)) {
            lastSignature = current;
            scroll = Math.min(scroll, Math.max(0, entries() - visibleRows()));
            rebuildRows();
        }
    }
    private void rebuildRows() {
        rowButtons.forEach(this::removeWidget); rowButtons.clear();
        int count = Math.min(visibleRows(), Math.max(0, entries() - scroll));
        for (int visual = 0; visual < count; visual++) {
            int entry = scroll + visual; boolean death = deathVisible() && entry == 0;
            int anchor = entry - (deathVisible() ? 1 : 0); int y = topPos + ROW_Y + visual * ROW_H + 5;
            if (!death) {
                addRowButton(Component.literal("↑"), leftPos + 6, y, 13, 600 + anchor);
                addRowButton(Component.literal("↓"), leftPos + 21, y, 13, 700 + anchor);
            }
            addRowButton(Component.translatable("gui.endercompass.go"), leftPos + 158, y, 34, death ? 301 : anchor);
            addRowButton(Component.translatable("gui.endercompass.teleport_short"), leftPos + 194, y, 66, death ? 302 : 500 + anchor);
            addRowButton(Component.literal("×"), leftPos + 262, y, 28, death ? 303 : 100 + anchor);
        }
    }
    private void addRowButton(Component label, int x, int y, int width, int id) {
        Button button = Button.builder(label, ignored -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                .bounds(x, y, width, 18).build();
        rowButtons.add(button); addRenderableWidget(button);
    }
    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, entries() - visibleRows()); int next = Math.clamp(scroll - (int)Math.signum(scrollY), 0, max);
        if (next != scroll) { scroll = next; rebuildRows(); return true; }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int count = Math.min(visibleRows(), Math.max(0, entries() - scroll));
        int listBottom = topPos + ROW_Y + Math.max(1, count) * ROW_H;
        for (int row = 0; row < count; row++) {
            int y = topPos + ROW_Y + row * ROW_H;
            boolean death = deathVisible() && scroll + row == 0;
            int rowColor = death ? 0xE05A1020 : (row % 2 == 0 ? 0xE0444444 : 0xE04D4D4D);
            g.fill(leftPos + 3, y, leftPos + imageWidth - 3, y + ROW_H - 1, rowColor);
        }
        if (entries() > visibleRows()) {
            int trackY = topPos + ROW_Y, trackH = visibleRows() * ROW_H;
            g.fill(leftPos + 294, trackY, leftPos + 298, trackY + trackH, 0xFF111111);
            int thumbH = Math.max(16, trackH * visibleRows() / entries());
            int thumbY = trackY + (trackH - thumbH) * scroll / Math.max(1, entries() - visibleRows());
            g.fill(leftPos + 294, thumbY, leftPos + 298, thumbY + thumbH, 0xFFAAAAAA);
        }
        if (menu.management()) {
            // Standard 176px Minecraft container centered below the destination list.
            g.fill(leftPos + 60, topPos + 134, leftPos + 240, topPos + imageHeight, 0xFF373737);
            g.fill(leftPos + 62, topPos + 136, leftPos + 238, topPos + imageHeight - 2, 0xFFC6C6C6);
            // Fuel module attached to the left of the destination list.
            g.fill(leftPos - 32, topPos + ROW_Y, leftPos, topPos + ROW_Y + 84, 0xFF373737);
            g.fill(leftPos - 30, topPos + ROW_Y + 2, leftPos - 2, topPos + ROW_Y + 82, 0xFFC6C6C6);
            drawSlot(g, -25, 28); drawSlot(g, -25, 52); drawSlot(g, -25, 76);
            drawPlaceholder(g, 0, -25, 28, Items.ENDER_PEARL);
            drawPlaceholder(g, 1, -25, 52, Items.CHORUS_FRUIT);
            drawPlaceholder(g, 2, -25, 76, Items.RECOVERY_COMPASS);
            for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) drawSlot(g, 69 + col * 18, 151 + row * 18);
            for (int col = 0; col < 9; col++) drawSlot(g, 69 + col * 18, 209);
        } else if (menu.memory() != null) {
            // Read-only stock indicator attached to the quick destination list.
            g.renderFakeItem(new ItemStack(Items.ENDER_PEARL), leftPos - 27, topPos + 28);
            g.renderFakeItem(new ItemStack(Items.CHORUS_FRUIT), leftPos - 27, topPos + 53);
            drawSmallAbsolute(g, Integer.toString(menu.memory().pearls()), leftPos - 9, topPos + 35, 0xFFFFFF);
            drawSmallAbsolute(g, Integer.toString(menu.memory().chorus()), leftPos - 9, topPos + 60, 0xFFFFFF);
        }
    }
    private void drawSlot(GuiGraphics g, int x, int y) { g.blitSprite(SLOT, leftPos + x - 1, topPos + y - 1, 18, 18); }
    private void drawPlaceholder(GuiGraphics g, int slotIndex, int x, int y, net.minecraft.world.item.Item expected) {
        if (menu.getSlot(slotIndex).hasItem()) return;
        g.setColor(1f, 1f, 1f, .28f);
        g.renderFakeItem(new ItemStack(expected), leftPos + x, topPos + y);
        g.setColor(1f, 1f, 1f, 1f);
    }
    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int primary = 0xFFFFFF;
        int secondary = 0xC0C0C0;
        g.drawCenteredString(font, title, imageWidth / 2, 6, primary);
        var memory = menu.memory(); if (memory == null) return;
        int count = Math.min(visibleRows(), Math.max(0, entries() - scroll));
        for (int visual = 0; visual < count; visual++) {
            int entry = scroll + visual, y = ROW_Y + visual * ROW_H + 3;
            if (deathVisible() && entry == 0) {
                var d = menu.lastDeath().get();
                g.drawString(font, "☠ " + Component.translatable("gui.endercompass.last_death").getString(), 36, y, 0xFFFF55, false);
                String location = dimensionName(d.dimension().location()) + ": " + coordinates(d.pos());
                drawSmall(g, location, 36, y + 13, secondary);
                drawTeleportCost(g, 36 + smallTextWidth(location) + 3, y + 12, d.dimension().location());
            } else {
                int index = entry - (deathVisible() ? 1 : 0); AnchorData a = memory.anchors().get(index);
                int dye = net.minecraft.world.item.DyeColor.byId(a.bannerColor()).getTextureDiffuseColor();
                g.fill(36, y + 1, 43, y + 21, 0xFF000000 | dye);
                String active = memory.activeAnchor().filter(a.id()::equals).isPresent() ? "▶ " : "";
                g.drawString(font, active + font.plainSubstrByWidth(a.name(), 82), 47, y, primary, false);
                String detail = a.status() == AnchorData.Status.NO_SIGNAL
                        ? Component.translatable("status.endercompass.signal_lost").getString()
                        : dimensionName(a.dimension()) + ": " + coordinates(a.pos());
                drawSmall(g, detail, 47, y + 13, a.status() == AnchorData.Status.NO_SIGNAL ? 0xAA2020 : secondary);
                if (a.status() != AnchorData.Status.NO_SIGNAL) {
                    int costX = 47 + smallTextWidth(detail) + 3;
                    drawTeleportCost(g, costX, y + 12, a.dimension());
                    if (a.type() == AnchorData.Type.RESPAWN_ANCHOR) {
                        drawSmall(g, "· " + a.knownCharges() + "/4", costX + teleportCostWidth(a.dimension()) + 2, y + 13, secondary);
                    }
                }
            }
        }
        if (menu.management()) {
            g.drawString(font, Component.translatable("container.inventory"), 69, 140, 0x404040, false);
        }
    }
    private void drawSmall(GuiGraphics g, String text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().scale(0.5f, 0.5f, 1f);
        g.drawString(font, font.plainSubstrByWidth(text, 260), x * 2, y * 2, color, false);
        g.pose().popPose();
    }
    private void drawSmallAbsolute(GuiGraphics g, String text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().scale(0.5f, 0.5f, 1f);
        g.drawString(font, text, x * 2, y * 2, color, false);
        g.pose().popPose();
    }
    private int smallTextWidth(String text) { return (font.width(text) + 1) / 2; }
    private void drawTinyItem(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 100);
        g.pose().scale(0.5f, 0.5f, 1f);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }
    private void drawTeleportCost(GuiGraphics g, int x, int y, ResourceLocation target) {
        drawTinyItem(g, new ItemStack(Items.ENDER_PEARL), x, y);
        drawSmall(g, "1", x + 8, y + 2, 0xD8D8D8);
        if (isCrossDimension(target)) {
            drawTinyItem(g, new ItemStack(Items.CHORUS_FRUIT), x + 15, y);
            drawSmall(g, "8", x + 23, y + 2, 0xD8D8D8);
        }
    }
    private int teleportCostWidth(ResourceLocation target) { return isCrossDimension(target) ? 29 : 14; }
    private boolean isCrossDimension(ResourceLocation target) {
        return minecraft.level != null && !minecraft.level.dimension().location().equals(target);
    }
    private String dimensionName(ResourceLocation dimension) {
        return switch (dimension.getPath()) {
            case "overworld" -> Component.translatable("dimension.endercompass.overworld").getString();
            case "the_nether" -> Component.translatable("dimension.endercompass.nether").getString();
            case "the_end" -> Component.translatable("dimension.endercompass.the_end").getString();
            default -> dimension.getPath();
        };
    }
    private String coordinates(net.minecraft.core.BlockPos pos) { return pos.getX() + ", " + pos.getY() + ", " + pos.getZ(); }
    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial); super.render(g, mouseX, mouseY, partial); renderTooltip(g, mouseX, mouseY);
        if (menu.management()) {
            int relativeX = mouseX - leftPos, relativeY = mouseY - topPos;
            if (relativeX >= -26 && relativeX < -6) {
                if (relativeY >= 27 && relativeY < 47) g.renderTooltip(font, Component.translatable("item.minecraft.ender_pearl"), mouseX, mouseY);
                else if (relativeY >= 51 && relativeY < 71) g.renderTooltip(font, Component.translatable("item.minecraft.chorus_fruit"), mouseX, mouseY);
                else if (relativeY >= 75 && relativeY < 95) g.renderTooltip(font, Component.translatable("item.minecraft.recovery_compass"), mouseX, mouseY);
            }
        }
    }
}
