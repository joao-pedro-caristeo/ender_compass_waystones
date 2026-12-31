package dev.joaopvilela.endercompass.client;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.joaopvilela.endercompass.CompassMenu;
import dev.joaopvilela.endercompass.Memory;
import dev.joaopvilela.endercompass.Platform;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BannerBlock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The two approved vanilla-style screens: destinations list and fuel panel. */
public final class CompassScreen extends AbstractContainerScreen<CompassMenu> {
    private static final int TEXT = 0xE0E0E0, MUTED = 0xA0A0A0, YELLOW = 0xFFFF55, RED = 0xFF5555, WHITE = 0xFFFFFF, LABEL = 0x404040;
    private static final int PAGE = 5, ROW_H = 20, PITCH = 22;
    private static final int INFO_X = 44, INFO_W = 170, GO_X = 216, GO_W = 34, TP_X = 252, TP_W = 64, X_X = 318, ROW_W = 338;
    private static final int LIST_Y = 44, PAGER_Y = LIST_Y + PAGE * PITCH + 10, PAGE_LABEL_Y = PAGER_Y + 26, HINT_Y = PAGE_LABEL_Y + 14;

    private int page;
    private String signature = "";
    private final List<Object[]> tooltips = new ArrayList<>(); // x, y, w, h, text

    public CompassScreen(CompassMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        if (menu.management) { imageWidth = 176; imageHeight = 166; } else { imageWidth = ROW_W; imageHeight = HINT_Y + 10; }
    }

    private ItemStack stack() { return menu.compass(); }

    private static final class Entry { final boolean death; final int index; Entry(boolean d, int i) { death = d; index = i; } }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        if (Memory.death(stack()) != null) list.add(new Entry(true, -1));
        for (int i = 0; i < Memory.anchors(stack()).size(); i++) list.add(new Entry(false, i));
        return list;
    }

    private int pages() { return Math.max(1, (entries().size() + PAGE - 1) / PAGE); }
    private int playerDim() { return minecraft.player.dimension.getId(); }
    private boolean cooldown() { return minecraft.player.getCooldowns().isOnCooldown(Items.COMPASS); }

    private String blocker(int dim, Memory.Anchor anchor) {
        if (anchor != null && anchor.status == Memory.DIMENSION_UNAVAILABLE) return I18n.get("status.endercompass.dimension_unavailable");
        if (anchor != null && anchor.status != Memory.VALID) return I18n.get("status.endercompass.signal_lost");
        ItemStack s = stack();
        boolean cross = dim != playerDim();
        if (Memory.pearls(s) < 1) return I18n.get("gui.endercompass.need_pearl");
        if (cross && Memory.chorus(s) < 8) return I18n.get("gui.endercompass.need_chorus", Memory.chorus(s));
        if (s.getMaxDamage() - s.getDamageValue() < (cross ? 4 : 1)) return I18n.get("message.endercompass.durability_missing");
        if (cooldown()) return I18n.get("message.endercompass.cooldown");
        return null;
    }

    private String sig() {
        ItemStack s = stack();
        return page + "|" + (s.hasTag() ? s.getTag().toString() : "") + "|" + s.getDamageValue() + cooldown();
    }

    @Override protected void init() {
        super.init();
        page = Math.min(page, pages() - 1);
        rebuild();
    }

    @Override public void tick() {
        super.tick();
        if (!sig().equals(signature)) { page = Math.min(page, pages() - 1); rebuild(); }
    }

    private void rebuild() {
        buttons.clear();
        children.clear();
        tooltips.clear();
        signature = sig();
        if (menu.management) {
            addButton(new Button(leftPos + (imageWidth - 200) / 2, topPos + imageHeight + 8, 200, 20, I18n.get("gui.endercompass.back"), b -> Platform.INSTANCE.sendButton(CompassMenu.SHOW_DESTINATIONS)));
            return;
        }
        List<Entry> entries = entries();
        if (entries.isEmpty()) return;
        List<Memory.Anchor> anchors = Memory.anchors(stack());
        String teleport = I18n.get("gui.endercompass.teleport_short"), go = I18n.get("gui.endercompass.go");
        for (int v = 0; v < PAGE && page * PAGE + v < entries.size(); v++) {
            Entry e = entries.get(page * PAGE + v);
            int y = topPos + LIST_Y + v * PITCH;
            if (e.death) {
                int[] d = Memory.death(stack());
                add(CompassMenu.TRACK_DEATH, GO_X, y, GO_W, go, true, Memory.trackingDeath(stack()), null);
                String why = blocker(d[0], null);
                add(CompassMenu.TELEPORT_DEATH, TP_X, y, TP_W, teleport, why == null, false, why);
                add(CompassMenu.CLEAR_DEATH, X_X, y, 20, "\u00d7", true, false, I18n.get("gui.endercompass.delete"));
            } else {
                Memory.Anchor a = anchors.get(e.index);
                add(CompassMenu.UP + e.index, 0, y, 20, "\u2191", e.index > 0, false, null);
                add(CompassMenu.DOWN + e.index, 22, y, 20, "\u2193", e.index < anchors.size() - 1, false, null);
                add(e.index, GO_X, y, GO_W, go, true, a.id.equals(Memory.active(stack())) && !Memory.trackingDeath(stack()), null);
                String why = blocker(a.dim, a);
                add(CompassMenu.TELEPORT + e.index, TP_X, y, TP_W, teleport, why == null, false, why);
                add(CompassMenu.REMOVE + e.index, X_X, y, 20, "\u00d7", true, false, I18n.get("gui.endercompass.delete"));
            }
        }
        int px = leftPos + (ROW_W - 200) / 2;
        Button prev = addButton(new Button(px, topPos + PAGER_Y, 95, 20, I18n.get("gui.endercompass.previous"), b -> turn(-1)));
        Button next = addButton(new Button(px + 105, topPos + PAGER_Y, 95, 20, I18n.get("gui.endercompass.next"), b -> turn(1)));
        prev.active = page > 0;
        next.active = page < pages() - 1;
    }

    private void add(final int id, int x, int y, int w, String label, boolean enabled, boolean highlight, String tip) {
        Button b = addButton(new Button(leftPos + x, y, w, ROW_H, highlight ? "\u00a7e" + label : label, btn -> Platform.INSTANCE.sendButton(id)));
        b.active = enabled;
        if (tip != null) tooltips.add(new Object[]{leftPos + x, y, w, ROW_H, tip});
    }

    private void turn(int delta) {
        int n = Math.max(0, Math.min(pages() - 1, page + delta));
        if (n != page) { page = n; rebuild(); }
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!menu.management && amount != 0) { turn(amount > 0 ? -1 : 1); return true; }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    // ------------------------------------------------------------------ drawing

    // ------------------------------------------------------------------ channel

    private final PortalFx portal = new PortalFx();
    private boolean channeling() { return menu.channelTotal() > 0; }
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return channeling() || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void render(int mouseX, int mouseY, float partial) {
        if (channeling()) { portal.draw((x1, y1, x2, y2, c) -> fill(x1, y1, x2, y2, c), width, height, menu.channelLeft(), menu.channelTotal()); return; }
        renderBackground();
        super.render(mouseX, mouseY, partial);
        renderTooltip(mouseX, mouseY);
        for (Object[] t : tooltips) {
            int x = (Integer) t[0], y = (Integer) t[1];
            if (mouseX >= x && mouseX < x + (Integer) t[2] && mouseY >= y && mouseY < y + (Integer) t[3]) renderTooltip(Arrays.asList((String) t[4]), mouseX, mouseY);
        }
        if (!menu.management) rowTooltip(mouseX, mouseY); else fuelTooltip(mouseX, mouseY);
    }

    @Override protected void renderBg(float partial, int mouseX, int mouseY) {
        if (menu.management) drawFuel(); else drawDestinations();
    }

    @Override protected void renderLabels(int mouseX, int mouseY) {
        if (!menu.management) return;
        font.draw(I18n.get("gui.endercompass.title"), 8, 6, LABEL);
        font.draw(I18n.get("container.inventory"), 8, imageHeight - 94 + 2, LABEL);
    }

    private void item(ItemStack s, int x, int y, String count) {
        itemRenderer.renderGuiItem(s, x, y);
        if (count != null) itemRenderer.renderGuiItemDecorations(font, s, x, y, count);
    }

    private void ghost(ItemStack s, int x, int y) {
        item(s, x, y, null);
        GlStateManager.disableDepthTest();
        fill(x, y, x + 16, y + 16, 0xB08B8B8B);
        GlStateManager.enableDepthTest();
    }

    private void drawDestinations() {
        int cx = leftPos + ROW_W / 2;
        ItemStack s = stack();
        drawCenteredString(font, I18n.get("gui.endercompass.title"), cx, topPos, WHITE);
        String active = activeName();
        if (active != null) {
            String label = I18n.get("gui.endercompass.active");
            int w = font.width(label) + 4 + font.width(active), x = cx - w / 2;
            font.drawShadow(label, x, topPos + 13, YELLOW);
            font.drawShadow(active, x + font.width(label) + 4, topPos + 13, WHITE);
        }
        drawCenteredString(font, I18n.get("gui.endercompass.durability", s.getMaxDamage() - s.getDamageValue(), s.getMaxDamage()), cx, topPos + 26, MUTED);
        int sx = leftPos - 26, sy = topPos + LIST_Y;
        counted(new ItemStack(Items.ENDER_PEARL), Memory.pearls(s), sx, sy + 2);
        counted(new ItemStack(Items.CHORUS_FRUIT), Memory.chorus(s), sx, sy + 2 + PITCH);
        List<Entry> entries = entries();
        if (entries.isEmpty()) {
            drawCenteredString(font, I18n.get("message.endercompass.no_destinations"), cx, topPos + LIST_Y + 20, TEXT);
            drawCenteredString(font, I18n.get("message.endercompass.banner_hint"), cx, topPos + LIST_Y + 34, MUTED);
        } else {
            for (int v = 0; v < PAGE && page * PAGE + v < entries.size(); v++) row(entries.get(page * PAGE + v), topPos + LIST_Y + v * PITCH);
            drawCenteredString(font, I18n.get("gui.endercompass.page", page + 1, pages()), cx, topPos + PAGE_LABEL_Y, MUTED);
        }
        drawCenteredString(font, I18n.get("gui.endercompass.fuel_hint"), cx, topPos + HINT_Y, MUTED);
    }

    private void counted(ItemStack s, int count, int x, int y) { if (count <= 0) ghost(s, x, y); else item(s, x, y, String.valueOf(count)); }

    private String activeName() {
        if (Memory.trackingDeath(stack())) return I18n.get("gui.endercompass.last_death");
        java.util.UUID id = Memory.active(stack());
        if (id == null) return null;
        for (Memory.Anchor a : Memory.anchors(stack())) if (a.id.equals(id)) return a.name;
        return null;
    }

    private String dimName(int dim) {
        switch (dim) {
            case 0: return I18n.get("dimension.endercompass.overworld");
            case -1: return I18n.get("dimension.endercompass.nether");
            case 1: return I18n.get("dimension.endercompass.the_end");
            default: return "DIM " + dim;
        }
    }

    private String distance(int dim, int x, int y, int z) {
        if (dim != playerDim()) return dimName(dim);
        return Math.round(Math.sqrt(minecraft.player.distanceToSqr(x + .5, y, z + .5))) + "m";
    }

    private String trim(String text, int width) {
        if (font.width(text) <= width) return text;
        int dots = font.width("...");
        String cut = text;
        while (!cut.isEmpty() && font.width(cut) + dots > width) cut = cut.substring(0, cut.length() - 1);
        return cut + "...";
    }

    private void row(Entry e, int y) {
        int x = leftPos + INFO_X;
        fill(x, y, x + INFO_W, y + ROW_H, 0xFF464646);
        fill(x + 1, y + 1, x + INFO_W - 1, y + ROW_H - 1, 0xFF121112);
        ItemStack s = stack();
        String name, right; int nameColor, rightColor = TEXT, dim; boolean cost = true;
        if (e.death) {
            int[] d = Memory.death(s);
            item(new ItemStack(Items.COMPASS), x + 2, y + 2, null);
            name = I18n.get("gui.endercompass.last_death"); nameColor = RED; dim = d[0];
            right = distance(d[0], d[1], d[2], d[3]);
        } else {
            Memory.Anchor a = Memory.anchors(s).get(e.index);
            item(new ItemStack(BannerBlock.byColor(DyeColor.byId(a.color))), x + 2, y + 2, null);
            name = a.name; dim = a.dim;
            if (a.status != Memory.VALID) {
                nameColor = MUTED; cost = false; rightColor = RED;
                right = I18n.get(a.status == Memory.DIMENSION_UNAVAILABLE ? "status.endercompass.dimension_unavailable" : "status.endercompass.signal_lost");
            } else {
                nameColor = a.id.equals(Memory.active(s)) && !Memory.trackingDeath(s) ? YELLOW : TEXT;
                right = distance(a.dim, a.pos.getX(), a.pos.getY(), a.pos.getZ());
            }
        }
        int cursor = x + INFO_W - 5 - font.width(right);
        font.drawShadow(right, cursor, y + 6, rightColor);
        cursor -= 6;
        if (cost) {
            if (dim != playerDim()) cursor = cost(new ItemStack(Items.CHORUS_FRUIT), 8, Memory.chorus(s) >= 8, cursor, y) - 3;
            cursor = cost(new ItemStack(Items.ENDER_PEARL), 1, Memory.pearls(s) >= 1, cursor, y);
        }
        int nameX = x + 20;
        font.drawShadow(trim(name, cursor - 4 - nameX), nameX, y + 6, nameColor);
    }

    private int cost(ItemStack icon, int amount, boolean enough, int right, int y) {
        String t = String.valueOf(amount);
        int tx = right - font.width(t);
        font.drawShadow(t, tx, y + 6, enough ? TEXT : RED);
        item(icon, tx - 17, y + 2, null);
        return tx - 17;
    }

    private void drawFuel() {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        fill(x + 1, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        fill(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
        fill(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        // Compass in a large slot, fuel feeding it from the sides.
        int bx = x + 75, by = y + 18;
        fill(bx, by, bx + 26, by + 26, 0xFF8B8B8B);
        fill(bx, by, bx + 25, by + 1, 0xFF373737);
        fill(bx, by, bx + 1, by + 25, 0xFF373737);
        fill(bx + 1, by + 25, bx + 26, by + 26, 0xFFFFFFFF);
        fill(bx + 25, by + 1, bx + 26, by + 26, 0xFFFFFFFF);
        item(stack(), bx + 5, by + 5, "");
        arrow(x + 52, y + 29, true);
        arrow(x + 106, y + 29, false);
        for (Slot slot : menu.slots) {
            if (slot.x < 0) continue;
            int sx = x + slot.x - 1, sy = y + slot.y - 1;
            fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
            fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
            fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
            fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
        }
        if (!menu.getSlot(0).hasItem()) ghost(new ItemStack(Items.ENDER_PEARL), x + 31, y + 25);
        if (!menu.getSlot(1).hasItem()) ghost(new ItemStack(Items.CHORUS_FRUIT), x + 129, y + 25);
    }

    private void arrow(int x, int y, boolean right) {
        int c = 0xFF8B8B8B, w = 20;
        if (right) {
            fill(x, y + 3, x + w - 5, y + 7, c);
            for (int i = 0; i < 5; i++) fill(x + w - 5 + i, y + i, x + w - 4 + i, y + 10 - i, c);
        } else {
            fill(x + 5, y + 3, x + w, y + 7, c);
            for (int i = 0; i < 5; i++) fill(x + 4 - i, y + i, x + 5 - i, y + 10 - i, c);
        }
    }

    private void rowTooltip(int mouseX, int mouseY) {
        int relX = mouseX - leftPos - INFO_X, relY = mouseY - topPos - LIST_Y;
        if (relX < 0 || relX >= INFO_W || relY < 0 || relY % PITCH >= ROW_H || relY / PITCH >= PAGE) return;
        List<Entry> entries = entries();
        int index = page * PAGE + relY / PITCH;
        if (index >= entries.size()) return;
        Entry e = entries.get(index);
        List<String> lines = new ArrayList<>();
        if (e.death) {
            int[] d = Memory.death(stack());
            lines.add("\u00a7c" + I18n.get("gui.endercompass.last_death"));
            lines.add("\u00a77" + dimName(d[0]) + ": " + d[1] + ", " + d[2] + ", " + d[3]);
        } else {
            Memory.Anchor a = Memory.anchors(stack()).get(e.index);
            lines.add(a.name);
            lines.add("\u00a77" + dimName(a.dim) + ": " + a.pos.getX() + ", " + a.pos.getY() + ", " + a.pos.getZ());
        }
        renderTooltip(lines, mouseX, mouseY);
    }

    private void fuelTooltip(int mouseX, int mouseY) {
        Slot slot = hoveredSlot;
        if (slot == null || slot.hasItem()) return;
        int index = menu.slots.indexOf(slot);
        if (index < 0 || index > 1) return;
        ItemStack s = new ItemStack(index == 0 ? Items.ENDER_PEARL : Items.CHORUS_FRUIT);
        renderTooltip(Arrays.asList(s.getHoverName().getColoredString(), "\u00a77" + I18n.get("gui.endercompass.slot_limit", slot.getMaxStackSize())), mouseX, mouseY);
    }
}
