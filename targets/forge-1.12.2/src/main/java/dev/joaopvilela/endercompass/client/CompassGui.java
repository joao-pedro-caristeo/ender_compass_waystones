package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.common.ButtonMessage;
import dev.joaopvilela.endercompass.common.CompassContainer;
import dev.joaopvilela.endercompass.common.Memory;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The two approved vanilla-style screens: destinations list and fuel panel. */
public final class CompassGui extends GuiContainer {
    private static final int TEXT = 0xE0E0E0, MUTED = 0xA0A0A0, YELLOW = 0xFFFF55, RED = 0xFF5555, WHITE = 0xFFFFFF, LABEL = 0x404040;
    private static final int PAGE = 5, ROW_H = 20, PITCH = 22;
    private static final int INFO_X = 44, INFO_W = 170, GO_X = 216, GO_W = 34, TP_X = 252, TP_W = 64, X_X = 318, ROW_W = 338;
    private static final int LIST_Y = 44, PAGER_Y = LIST_Y + PAGE * PITCH + 10, PAGE_LABEL_Y = PAGER_Y + 26, HINT_Y = PAGE_LABEL_Y + 14;
    private static final int PREV = 10000, NEXT = 10001;

    private final CompassContainer menu;
    private int page;
    private String signature = "";
    private final List<String[]> tooltips = new ArrayList<>(); // x, y, w, h, text lines

    public CompassGui(CompassContainer menu) {
        super(menu);
        this.menu = menu;
        if (menu.management) { xSize = 176; ySize = 166; } else { xSize = ROW_W; ySize = HINT_Y + 10; }
    }

    private ItemStack stack() { return menu.compass(); }

    private final class Entry { final boolean death; final int index; Entry(boolean d, int i) { death = d; index = i; } }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        if (Memory.death(stack()) != null) list.add(new Entry(true, -1));
        for (int i = 0; i < Memory.anchors(stack()).size(); i++) list.add(new Entry(false, i));
        return list;
    }

    private int pages() { return Math.max(1, (entries().size() + PAGE - 1) / PAGE); }

    private String blocker(int dim, Memory.Anchor anchor) {
        if (anchor != null && anchor.status == Memory.DIMENSION_UNAVAILABLE) return I18n.format("status.endercompass.dimension_unavailable");
        if (anchor != null && anchor.status != Memory.VALID) return I18n.format("status.endercompass.signal_lost");
        ItemStack s = stack();
        boolean cross = dim != mc.player.dimension;
        if (Memory.pearls(s) < 1) return I18n.format("gui.endercompass.need_pearl");
        if (cross && Memory.chorus(s) < 8) return I18n.format("gui.endercompass.need_chorus", Memory.chorus(s));
        if (s.getMaxDamage() - s.getItemDamage() < (cross ? 4 : 1)) return I18n.format("message.endercompass.durability_missing");
        if (mc.player.getCooldownTracker().hasCooldown(Items.COMPASS)) return I18n.format("message.endercompass.cooldown");
        return null;
    }

    private String sig() {
        ItemStack s = stack();
        return page + "|" + (s.hasTagCompound() ? s.getTagCompound().toString() : "") + "|" + s.getItemDamage() + mc.player.getCooldownTracker().hasCooldown(Items.COMPASS);
    }

    @Override
    public void initGui() {
        super.initGui();
        page = Math.min(page, pages() - 1);
        rebuild();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!sig().equals(signature)) { page = Math.min(page, pages() - 1); rebuild(); }
    }

    private void rebuild() {
        buttonList.clear();
        tooltips.clear();
        signature = sig();
        if (menu.management) {
            buttonList.add(new GuiButton(CompassContainer.SHOW_DESTINATIONS, guiLeft + (xSize - 200) / 2, guiTop + ySize + 8, 200, 20, I18n.format("gui.endercompass.back")));
            return;
        }
        List<Entry> entries = entries();
        if (entries.isEmpty()) return;
        List<Memory.Anchor> anchors = Memory.anchors(stack());
        String teleport = I18n.format("gui.endercompass.teleport_short"), go = I18n.format("gui.endercompass.go");
        for (int v = 0; v < PAGE && page * PAGE + v < entries.size(); v++) {
            Entry e = entries.get(page * PAGE + v);
            int y = guiTop + LIST_Y + v * PITCH;
            if (e.death) {
                int[] d = Memory.death(stack());
                add(CompassContainer.TRACK_DEATH, GO_X, y, GO_W, go, true, Memory.trackingDeath(stack()), null);
                String why = blocker(d[0], null);
                add(CompassContainer.TELEPORT_DEATH, TP_X, y, TP_W, teleport, why == null, false, why);
                add(CompassContainer.CLEAR_DEATH, X_X, y, 20, "\u00d7", true, false, I18n.format("gui.endercompass.delete"));
            } else {
                Memory.Anchor a = anchors.get(e.index);
                add(CompassContainer.UP + e.index, 0, y, 20, "\u2191", e.index > 0, false, null);
                add(CompassContainer.DOWN + e.index, 22, y, 20, "\u2193", e.index < anchors.size() - 1, false, null);
                add(e.index, GO_X, y, GO_W, go, true, a.id.equals(Memory.active(stack())) && !Memory.trackingDeath(stack()), null);
                String why = blocker(a.dim, a);
                add(CompassContainer.TELEPORT + e.index, TP_X, y, TP_W, teleport, why == null, false, why);
                add(CompassContainer.REMOVE + e.index, X_X, y, 20, "\u00d7", true, false, I18n.format("gui.endercompass.delete"));
            }
        }
        int px = guiLeft + (ROW_W - 200) / 2;
        GuiButton prev = new GuiButton(PREV, px, guiTop + PAGER_Y, 95, 20, I18n.format("gui.endercompass.previous"));
        GuiButton next = new GuiButton(NEXT, px + 105, guiTop + PAGER_Y, 95, 20, I18n.format("gui.endercompass.next"));
        prev.enabled = page > 0;
        next.enabled = page < pages() - 1;
        buttonList.add(prev);
        buttonList.add(next);
    }

    private void add(int id, int x, int y, int w, String label, boolean enabled, boolean highlight, String tip) {
        GuiButton b = new GuiButton(id, guiLeft + x, y, w, ROW_H, label);
        b.enabled = enabled;
        if (highlight) b.packedFGColour = YELLOW;
        buttonList.add(b);
        if (tip != null) tooltips.add(new String[]{String.valueOf(guiLeft + x), String.valueOf(y), String.valueOf(w), String.valueOf(ROW_H), tip});
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == PREV || button.id == NEXT) { turn(button.id == PREV ? -1 : 1); return; }
        EnderCompass.NET.sendToServer(new ButtonMessage(button.id));
    }

    private void turn(int delta) {
        int n = Math.max(0, Math.min(pages() - 1, page + delta));
        if (n != page) { page = n; rebuild(); }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (!menu.management && wheel != 0) turn(wheel > 0 ? -1 : 1);
    }

    // ------------------------------------------------------------------ drawing

    // ------------------------------------------------------------------ channel

    private final PortalFx portal = new PortalFx();
    private boolean channeling() { return menu.channelTotal() > 0; }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (!channeling()) super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        if (channeling()) { portal.draw((x1, y1, x2, y2, c) -> drawRect(x1, y1, x2, y2, c), width, height, menu.channelLeft(), menu.channelTotal()); return; }
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partial);
        renderHoveredToolTip(mouseX, mouseY);
        for (String[] t : tooltips) {
            int x = Integer.parseInt(t[0]), y = Integer.parseInt(t[1]);
            if (mouseX >= x && mouseX < x + Integer.parseInt(t[2]) && mouseY >= y && mouseY < y + Integer.parseInt(t[3])) drawHoveringText(Arrays.asList(t[4]), mouseX, mouseY);
        }
        if (!menu.management) rowTooltip(mouseX, mouseY);
        else fuelTooltip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        if (menu.management) drawFuel(); else drawDestinations();
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        if (!menu.management) return;
        fontRenderer.drawString(I18n.format("gui.endercompass.title"), 8, 6, LABEL);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, ySize - 94 + 2, LABEL);
    }

    private void item(ItemStack s, int x, int y, String count) {
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(s, x, y);
        if (count != null) itemRender.renderItemOverlayIntoGUI(fontRenderer, s, x, y, count);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private void ghost(ItemStack s, int x, int y) {
        item(s, x, y, null);
        GlStateManager.disableDepth();
        drawRect(x, y, x + 16, y + 16, 0xB08B8B8B);
        GlStateManager.enableDepth();
    }

    private void drawDestinations() {
        int cx = guiLeft + ROW_W / 2;
        ItemStack s = stack();
        drawCenteredString(fontRenderer, I18n.format("gui.endercompass.title"), cx, guiTop, WHITE);
        String active = activeName();
        if (active != null) {
            String label = I18n.format("gui.endercompass.active");
            int w = fontRenderer.getStringWidth(label) + 4 + fontRenderer.getStringWidth(active), x = cx - w / 2;
            fontRenderer.drawStringWithShadow(label, x, guiTop + 13, YELLOW);
            fontRenderer.drawStringWithShadow(active, x + fontRenderer.getStringWidth(label) + 4, guiTop + 13, WHITE);
        }
        drawCenteredString(fontRenderer, I18n.format("gui.endercompass.durability", s.getMaxDamage() - s.getItemDamage(), s.getMaxDamage()), cx, guiTop + 26, MUTED);
        int sx = guiLeft - 26, sy = guiTop + LIST_Y;
        counted(new ItemStack(Items.ENDER_PEARL), Memory.pearls(s), sx, sy + 2);
        counted(new ItemStack(Items.CHORUS_FRUIT), Memory.chorus(s), sx, sy + 2 + PITCH);
        List<Entry> entries = entries();
        if (entries.isEmpty()) {
            drawCenteredString(fontRenderer, I18n.format("message.endercompass.no_destinations"), cx, guiTop + LIST_Y + 20, TEXT);
            drawCenteredString(fontRenderer, I18n.format("message.endercompass.banner_hint"), cx, guiTop + LIST_Y + 34, MUTED);
        } else {
            for (int v = 0; v < PAGE && page * PAGE + v < entries.size(); v++) row(entries.get(page * PAGE + v), guiTop + LIST_Y + v * PITCH);
            drawCenteredString(fontRenderer, I18n.format("gui.endercompass.page", page + 1, pages()), cx, guiTop + PAGE_LABEL_Y, MUTED);
        }
        drawCenteredString(fontRenderer, I18n.format("gui.endercompass.fuel_hint"), cx, guiTop + HINT_Y, MUTED);
    }

    private void counted(ItemStack s, int count, int x, int y) {
        if (count <= 0) ghost(s, x, y); else item(s, x, y, String.valueOf(count));
    }

    private String activeName() {
        if (Memory.trackingDeath(stack())) return I18n.format("gui.endercompass.last_death");
        java.util.UUID id = Memory.active(stack());
        if (id == null) return null;
        for (Memory.Anchor a : Memory.anchors(stack())) if (a.id.equals(id)) return a.name;
        return null;
    }

    private String dimName(int dim) {
        switch (dim) {
            case 0: return I18n.format("dimension.endercompass.overworld");
            case -1: return I18n.format("dimension.endercompass.nether");
            case 1: return I18n.format("dimension.endercompass.the_end");
            default: return "DIM " + dim;
        }
    }

    private String distance(int dim, int x, int y, int z) {
        if (dim != mc.player.dimension) return dimName(dim);
        return Math.round(Math.sqrt(mc.player.getDistanceSq(x + .5, y, z + .5))) + "m";
    }

    private void row(Entry e, int y) {
        int x = guiLeft + INFO_X;
        drawRect(x, y, x + INFO_W, y + ROW_H, 0xFF464646);
        drawRect(x + 1, y + 1, x + INFO_W - 1, y + ROW_H - 1, 0xFF121112);
        ItemStack s = stack();
        String name, right; int nameColor, rightColor = TEXT, dim; boolean cost = true;
        if (e.death) {
            int[] d = Memory.death(s);
            item(new ItemStack(Items.COMPASS), x + 2, y + 2, null);
            name = I18n.format("gui.endercompass.last_death"); nameColor = RED; dim = d[0];
            right = distance(d[0], d[1], d[2], d[3]);
        } else {
            Memory.Anchor a = Memory.anchors(s).get(e.index);
            item(ItemBanner.makeBanner(EnumDyeColor.byMetadata(a.color), null), x + 2, y + 2, null);
            name = a.name; dim = a.dim;
            if (a.status != Memory.VALID) {
                nameColor = MUTED; cost = false; rightColor = RED;
                right = I18n.format(a.status == Memory.DIMENSION_UNAVAILABLE ? "status.endercompass.dimension_unavailable" : "status.endercompass.signal_lost");
            } else {
                nameColor = a.id.equals(Memory.active(s)) && !Memory.trackingDeath(s) ? YELLOW : TEXT;
                right = distance(a.dim, a.pos.getX(), a.pos.getY(), a.pos.getZ());
            }
        }
        int cursor = x + INFO_W - 5 - fontRenderer.getStringWidth(right);
        fontRenderer.drawStringWithShadow(right, cursor, y + 6, rightColor);
        cursor -= 6;
        if (cost) {
            if (dim != mc.player.dimension) cursor = cost(new ItemStack(Items.CHORUS_FRUIT), 8, Memory.chorus(s) >= 8, cursor, y) - 3;
            cursor = cost(new ItemStack(Items.ENDER_PEARL), 1, Memory.pearls(s) >= 1, cursor, y);
        }
        int nameX = x + 20, avail = cursor - 4 - nameX;
        String shown = fontRenderer.getStringWidth(name) > avail ? fontRenderer.trimStringToWidth(name, Math.max(0, avail - fontRenderer.getStringWidth("..."))) + "..." : name;
        fontRenderer.drawStringWithShadow(shown, nameX, y + 6, nameColor);
    }

    private int cost(ItemStack icon, int amount, boolean enough, int right, int y) {
        String t = String.valueOf(amount);
        int tx = right - fontRenderer.getStringWidth(t);
        fontRenderer.drawStringWithShadow(t, tx, y + 6, enough ? TEXT : RED);
        item(icon, tx - 17, y + 2, null);
        return tx - 17;
    }

    private void drawFuel() {
        int x = guiLeft, y = guiTop, w = xSize, h = ySize;
        drawRect(x + 1, y, x + w - 1, y + h, 0xFF000000);
        drawRect(x, y + 1, x + w, y + h - 1, 0xFF000000);
        drawRect(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
        drawRect(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        drawRect(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        // Compass in a large slot, fuel feeding it from the sides.
        int bx = x + 75, by = y + 18;
        drawRect(bx, by, bx + 26, by + 26, 0xFF8B8B8B);
        drawRect(bx, by, bx + 25, by + 1, 0xFF373737);
        drawRect(bx, by, bx + 1, by + 25, 0xFF373737);
        drawRect(bx + 1, by + 25, bx + 26, by + 26, 0xFFFFFFFF);
        drawRect(bx + 25, by + 1, bx + 26, by + 26, 0xFFFFFFFF);
        item(stack(), bx + 5, by + 5, "");
        arrow(x + 52, y + 29, true);
        arrow(x + 106, y + 29, false);
        for (Slot slot : inventorySlots.inventorySlots) {
            if (slot.xPos < 0) continue;
            int sx = x + slot.xPos - 1, sy = y + slot.yPos - 1;
            drawRect(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            drawRect(sx, sy, sx + 17, sy + 1, 0xFF373737);
            drawRect(sx, sy, sx + 1, sy + 17, 0xFF373737);
            drawRect(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
            drawRect(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
        }
        if (!inventorySlots.getSlot(0).getHasStack()) ghost(new ItemStack(Items.ENDER_PEARL), x + 31, y + 25);
        if (!inventorySlots.getSlot(1).getHasStack()) ghost(new ItemStack(Items.CHORUS_FRUIT), x + 129, y + 25);
    }

    private void arrow(int x, int y, boolean right) {
        int c = 0xFF8B8B8B, w = 20;
        if (right) {
            drawRect(x, y + 3, x + w - 5, y + 7, c);
            for (int i = 0; i < 5; i++) drawRect(x + w - 5 + i, y + i, x + w - 4 + i, y + 10 - i, c);
        } else {
            drawRect(x + 5, y + 3, x + w, y + 7, c);
            for (int i = 0; i < 5; i++) drawRect(x + 4 - i, y + i, x + 5 - i, y + 10 - i, c);
        }
    }

    private void rowTooltip(int mouseX, int mouseY) {
        int relX = mouseX - guiLeft - INFO_X, relY = mouseY - guiTop - LIST_Y;
        if (relX < 0 || relX >= INFO_W || relY < 0 || relY % PITCH >= ROW_H || relY / PITCH >= PAGE) return;
        List<Entry> entries = entries();
        int index = page * PAGE + relY / PITCH;
        if (index >= entries.size()) return;
        Entry e = entries.get(index);
        List<String> lines = new ArrayList<>();
        if (e.death) {
            int[] d = Memory.death(stack());
            lines.add("\u00a7c" + I18n.format("gui.endercompass.last_death"));
            lines.add("\u00a77" + dimName(d[0]) + ": " + d[1] + ", " + d[2] + ", " + d[3]);
        } else {
            Memory.Anchor a = Memory.anchors(stack()).get(e.index);
            lines.add(a.name);
            lines.add("\u00a77" + dimName(a.dim) + ": " + a.pos.getX() + ", " + a.pos.getY() + ", " + a.pos.getZ());
        }
        drawHoveringText(lines, mouseX, mouseY);
    }

    private void fuelTooltip(int mouseX, int mouseY) {
        Slot slot = getSlotUnderMouse();
        if (slot == null || slot.getHasStack()) return;
        int index = inventorySlots.inventorySlots.indexOf(slot);
        if (index < 0 || index > 1) return;
        ItemStack s = new ItemStack(index == 0 ? Items.ENDER_PEARL : Items.CHORUS_FRUIT);
        drawHoveringText(Arrays.asList(s.getDisplayName(), "\u00a77" + I18n.format("gui.endercompass.slot_limit", slot.getSlotStackLimit())), mouseX, mouseY);
    }
}
