package dev.joaopvilela.endercompass.common;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.UUID;

/** Shared by both screens. Destinations: buttons only. Fuel: two fuel slots plus the player inventory. */
public final class CompassContainer extends Container {
    public static final int TRACK_DEATH = 301, TELEPORT_DEATH = 302, CLEAR_DEATH = 303, SHOW_DESTINATIONS = 900;
    public static final int TELEPORT = 500, REMOVE = 100, UP = 600, DOWN = 700;
    private static final int HIDDEN = -10000;

    public final int compassSlot;
    public final boolean management;
    private final EntityPlayer player;
    private final UUID stackId;
    private final InventoryBasic fuel = new InventoryBasic("fuel", false, 2);
    private boolean loading;
    /** Channel progress for the screen: ticks left, total ticks. */
    private int channelLeft, channelTotal, sentLeft = -1, sentTotal = -1;

    public CompassContainer(EntityPlayer player, int compassSlot, boolean management) {
        this.player = player;
        this.compassSlot = compassSlot;
        this.management = management;
        ItemStack stack = compass();
        this.stackId = Logic.isCompass(stack) ? Memory.stackId(stack) : null;
        loading = true;
        if (Logic.isCompass(stack)) {
            int p = Memory.pearls(stack), c = Memory.chorus(stack);
            fuel.setInventorySlotContents(0, p > 0 ? new ItemStack(Items.ENDER_PEARL, p) : ItemStack.EMPTY);
            fuel.setInventorySlotContents(1, c > 0 ? new ItemStack(Items.CHORUS_FRUIT, c) : ItemStack.EMPTY);
        }
        loading = false;
        fuel.addInventoryChangeListener(inv -> save());
        int off = management ? 0 : HIDDEN;
        addSlotToContainer(new FuelSlot(0, 31 + off, 25, Items.ENDER_PEARL, Memory.MAX_PEARLS));
        addSlotToContainer(new FuelSlot(1, 129 + off, 25, Items.CHORUS_FRUIT, Memory.MAX_CHORUS));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlotToContainer(playerSlot(col + row * 9 + 9, 8 + col * 18 + off, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlotToContainer(playerSlot(col, 8 + col * 18 + off, 142));
    }

    public ItemStack compass() { return player.inventory.getStackInSlot(compassSlot); }
    public UUID stackId() { return stackId; }
    public int channelLeft() { return channelLeft; }
    public int channelTotal() { return channelTotal; }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (player.world.isRemote) return;
        int left = Logic.remaining(player), total = Logic.total(player);
        if (left == sentLeft && total == sentTotal) return;
        for (net.minecraft.inventory.IContainerListener l : listeners) { l.sendWindowProperty(this, 0, left); l.sendWindowProperty(this, 1, total); }
        sentLeft = left; sentTotal = total;
    }

    @Override
    public void updateProgressBar(int id, int data) {
        if (id == 0) channelLeft = data; else if (id == 1) channelTotal = data;
    }

    private boolean sameStack(ItemStack stack) {
        return stackId != null && Logic.isCompass(stack) && Memory.has(stack) && stackId.equals(Memory.stackId(stack));
    }

    private void save() {
        if (loading || player.world.isRemote) return;
        ItemStack stack = compass();
        if (!sameStack(stack)) return;
        Memory.setFuel(stack, fuel.getStackInSlot(0).getCount(), fuel.getStackInSlot(1).getCount());
    }

    private Slot playerSlot(int index, int x, int y) {
        return new Slot(player.inventory, index, x, y) {
            @Override public boolean canTakeStack(EntityPlayer p) { return index != compassSlot; }
            @Override public boolean isItemValid(ItemStack stack) { return index != compassSlot; }
        };
    }

    private final class FuelSlot extends Slot {
        private final Item item; private final int limit;
        FuelSlot(int index, int x, int y, Item item, int limit) { super(fuel, index, x, y); this.item = item; this.limit = limit; }
        @Override public boolean isItemValid(ItemStack stack) { return stack.getItem() == item; }
        @Override public int getSlotStackLimit() { return limit; }
        @Override public int getItemStackLimit(ItemStack stack) { return limit; }
    }

    @Override public boolean canInteractWith(EntityPlayer p) { return sameStack(compass()); }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        if (!management) return ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack() || !slot.canTakeStack(p)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), original = stack.copy();
        if (index < 2) {
            if (!mergeItemStack(stack, 2, inventorySlots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() == Items.ENDER_PEARL) {
            if (!mergeItemStack(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() == Items.CHORUS_FRUIT) {
            if (!mergeItemStack(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY); else slot.onSlotChanged();
        return original;
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        save();
    }

    /** Server side: one button press from the menu. */
    public void button(EntityPlayerMP p, int id) {
        ItemStack stack = compass();
        if (!sameStack(stack)) return;
        if (id == SHOW_DESTINATIONS) { save(); Logic.open(p, compassSlot, false); return; }
        if (id == TRACK_DEATH) { if (Logic.lastDeath(p) != null) Memory.setTrackingDeath(stack, true); return; }
        if (id == TELEPORT_DEATH) { Memory.setTrackingDeath(stack, true); Logic.start(p, stack, null, true); return; }
        if (id == CLEAR_DEATH) { Logic.clearDeath(p); Memory.setTrackingDeath(stack, false); Memory.setDeath(stack, null); return; }
        List<Memory.Anchor> anchors = Memory.anchors(stack);
        int base = id >= DOWN ? DOWN : id >= UP ? UP : id >= TELEPORT ? TELEPORT : id >= REMOVE ? REMOVE : 0;
        int index = id - base;
        if (index < 0 || index >= anchors.size()) return;
        Memory.Anchor anchor = anchors.get(index);
        if (base == 0) { Memory.setActive(stack, anchor.id); return; }
        if (base == TELEPORT) { Memory.setActive(stack, anchor.id); Logic.start(p, stack, anchor.id, false); return; }
        if (base == REMOVE) {
            anchors.remove(index);
            Memory.setAnchors(stack, anchors);
            if (anchor.id.equals(Memory.active(stack))) Memory.setActive(stack, null);
            return;
        }
        int to = index + (base == UP ? -1 : 1);
        if (to < 0 || to >= anchors.size()) return;
        anchors.set(index, anchors.get(to));
        anchors.set(to, anchor);
        Memory.setAnchors(stack, anchors);
    }
}
