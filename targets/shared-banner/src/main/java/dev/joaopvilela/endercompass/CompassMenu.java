package dev.joaopvilela.endercompass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.UUID;

/** Shared by both screens. Destinations: buttons only. Fuel: two fuel slots plus the player inventory. */
public final class CompassMenu extends AbstractContainerMenu {
    public static final int TRACK_DEATH = 301, TELEPORT_DEATH = 302, CLEAR_DEATH = 303, SHOW_DESTINATIONS = 900;
    public static final int TELEPORT = 500, REMOVE = 100, UP = 600, DOWN = 700;
    private static final int HIDDEN = -10000;

    public final int compassSlot;
    public final boolean management;
    private final Inventory inventory;
    private final UUID stackId;
    private final SimpleContainer fuel = new SimpleContainer(2);
    private boolean loading;
    /** Channel progress for the screen: ticks left, total ticks. */
    private final net.minecraft.world.inventory.ContainerData channel;

    public CompassMenu(int id, Inventory inventory, int compassSlot, boolean management) {
        super(Platform.INSTANCE.menuType(), id);
        this.inventory = inventory;
        this.compassSlot = compassSlot;
        this.management = management;
        this.channel = inventory.player.level.isClientSide ? new net.minecraft.world.inventory.SimpleContainerData(2)
                : new net.minecraft.world.inventory.ContainerData() {
                    @Override public int get(int index) { return index == 0 ? Core.remaining(inventory.player) : Core.total(inventory.player); }
                    @Override public void set(int index, int value) {}
                    @Override public int getCount() { return 2; }
                };
        addDataSlots(channel);
        ItemStack stack = compass();
        this.stackId = Core.isCompass(stack) && Memory.has(stack) ? Memory.stackId(stack) : null;
        loading = true;
        if (Core.isCompass(stack)) {
            int p = Memory.pearls(stack), c = Memory.chorus(stack);
            fuel.setItem(0, p > 0 ? new ItemStack(Items.ENDER_PEARL, p) : ItemStack.EMPTY);
            fuel.setItem(1, c > 0 ? new ItemStack(Items.CHORUS_FRUIT, c) : ItemStack.EMPTY);
        }
        loading = false;
        fuel.addListener(container -> save());
        int off = management ? 0 : HIDDEN;
        addSlot(new FuelSlot(0, 31 + off, 25, Items.ENDER_PEARL, Memory.MAX_PEARLS));
        addSlot(new FuelSlot(1, 129 + off, 25, Items.CHORUS_FRUIT, Memory.MAX_CHORUS));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(playerSlot(col + row * 9 + 9, 8 + col * 18 + off, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(playerSlot(col, 8 + col * 18 + off, 142));
    }

    public ItemStack compass() { return inventory.getItem(compassSlot); }
    public UUID stackId() { return stackId; }
    public int channelLeft() { return channel.get(0); }
    public int channelTotal() { return channel.get(1); }

    private boolean sameStack(ItemStack stack) {
        return stackId != null && Core.isCompass(stack) && Memory.has(stack) && stackId.equals(Memory.stackId(stack));
    }

    private void save() {
        if (loading || inventory.player.level.isClientSide) return;
        ItemStack stack = compass();
        if (!sameStack(stack)) return;
        Memory.setFuel(stack, fuel.getItem(0).getCount(), fuel.getItem(1).getCount());
    }

    private Slot playerSlot(final int index, int x, int y) {
        return new Slot(inventory, index, x, y) {
            @Override public boolean mayPickup(Player p) { return index != compassSlot; }
            @Override public boolean mayPlace(ItemStack stack) { return index != compassSlot; }
        };
    }

    private final class FuelSlot extends Slot {
        private final Item item; private final int limit;
        FuelSlot(int index, int x, int y, Item item, int limit) { super(fuel, index, x, y); this.item = item; this.limit = limit; }
        @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() == item; }
        @Override public int getMaxStackSize() { return limit; }
        @Override public int getMaxStackSize(ItemStack stack) { return limit; }
    }

    @Override public boolean stillValid(Player p) { return sameStack(compass()); }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (!management) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() == Items.ENDER_PEARL) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() == Items.CHORUS_FRUIT) {
            if (!moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return original;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        save();
    }

    /** Server side: one button press from the menu. */
    public void button(ServerPlayer p, int id) {
        ItemStack stack = compass();
        if (!sameStack(stack)) return;
        if (id == SHOW_DESTINATIONS) { save(); Core.open(p, compassSlot, false); return; }
        if (id == TRACK_DEATH) { if (Deaths.get(p) != null) Memory.setTrackingDeath(stack, true); return; }
        if (id == TELEPORT_DEATH) { Memory.setTrackingDeath(stack, true); Core.start(p, stack, null, true); return; }
        if (id == CLEAR_DEATH) { Deaths.clear(p); Memory.setTrackingDeath(stack, false); Memory.setDeath(stack, null); return; }
        List<Memory.Anchor> anchors = Memory.anchors(stack);
        int base = id >= DOWN ? DOWN : id >= UP ? UP : id >= TELEPORT ? TELEPORT : id >= REMOVE ? REMOVE : 0;
        int index = id - base;
        if (index < 0 || index >= anchors.size()) return;
        Memory.Anchor anchor = anchors.get(index);
        if (base == 0) { Memory.setActive(stack, anchor.id); return; }
        if (base == TELEPORT) { Memory.setActive(stack, anchor.id); Core.start(p, stack, anchor.id, false); return; }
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
