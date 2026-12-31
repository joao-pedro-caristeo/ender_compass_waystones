package dev.joaopvilela.endercompass.menu;

import dev.joaopvilela.endercompass.component.CompassMemory;
import dev.joaopvilela.endercompass.registry.ModComponents;
import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.teleport.TeleportChannelService;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** Vanilla-style transactional menu. Slots 0/1/2 belong to this exact Compass stack. */
public final class CompassMenu extends AbstractContainerMenu {
    public static final int INTERNAL_SLOTS = 3;
    public static final int BUTTON_TELEPORT_ACTIVE = 300, BUTTON_TRACK_DEATH = 301, BUTTON_TELEPORT_DEATH = 302,
            BUTTON_CLEAR_DEATH = 303, BUTTON_SHOW_DESTINATIONS = 900;
    private final Inventory inventory;
    private final int compassSlot;
    private final UUID stackId;
    private final boolean management;
    private java.util.Optional<GlobalPos> deathLocation;
    private final SimpleContainer internal = new SimpleContainer(INTERNAL_SLOTS);
    private boolean loading = true;
    /** Channel progress for the screen: ticks left, total ticks. */
    private final net.minecraft.world.inventory.ContainerData channel;

    public record Opening(int slot, boolean management, java.util.Optional<GlobalPos> death) {
        public static final net.minecraft.network.codec.StreamCodec<RegistryFriendlyByteBuf, Opening> CODEC =
                net.minecraft.network.codec.StreamCodec.of((buffer, opening) -> {
                    buffer.writeVarInt(opening.slot());
                    buffer.writeBoolean(opening.management());
                    buffer.writeBoolean(opening.death().isPresent());
                    opening.death().ifPresent(pos -> GlobalPos.STREAM_CODEC.encode(buffer, pos));
                }, CompassMenu::readOpening);
    }
    private static Opening readOpening(RegistryFriendlyByteBuf data) {
        int slot = data.readVarInt(); boolean management = data.readBoolean();
        return new Opening(slot, management, data.readBoolean() ? java.util.Optional.of(GlobalPos.STREAM_CODEC.decode(data)) : java.util.Optional.empty());
    }
    public CompassMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) { this(id, inventory, readOpening(data)); }
    public CompassMenu(int id, Inventory inventory, Opening opening) { this(id, inventory, opening.slot(), opening.management(), opening.death()); }
    public CompassMenu(int id, Inventory inventory, int slot, boolean management) {
        this(id, inventory, slot, management, inventory.player.getLastDeathLocation());
    }
    private CompassMenu(int id, Inventory inventory, int slot, boolean management, java.util.Optional<GlobalPos> deathLocation) {
        super(ModMenus.COMPASS.get(), id);
        this.inventory = inventory;
        this.compassSlot = slot;
        this.management = management;
        this.deathLocation = deathLocation;
        this.channel = inventory.player.level().isClientSide ? new net.minecraft.world.inventory.SimpleContainerData(2)
                : new net.minecraft.world.inventory.ContainerData() {
                    @Override public int get(int index) { return index == 0 ? dev.joaopvilela.endercompass.teleport.TeleportChannelService.remaining(inventory.player) : dev.joaopvilela.endercompass.teleport.TeleportChannelService.total(inventory.player); }
                    @Override public void set(int index, int value) {}
                    @Override public int getCount() { return 2; }
                };
        addDataSlots(channel);
        CompassMemory memory = stack().get(ModComponents.MEMORY.get());
        this.stackId = memory == null ? new UUID(0, 0) : memory.stackId();
        if (memory != null) {
            internal.setItem(0, new ItemStack(Items.ENDER_PEARL, memory.pearls()));
            internal.setItem(1, new ItemStack(Items.CHORUS_FRUIT, memory.chorus()));
        }
        ItemContainerContents stored = stack().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        ItemStack echo = stored.copyOne();
        if (!echo.isEmpty()) internal.setItem(2, echo);

        // Fuel screen: pearl and chorus feed the Compass from the sides, the Recovery Compass sits below it.
        addSlot(filtered(0, 31, 25, Items.ENDER_PEARL, 16));
        addSlot(filtered(1, 129, 25, Items.CHORUS_FRUIT, 64));
        addSlot(filtered(2, 80, 51, Items.RECOVERY_COMPASS, 1));
        // Standard 176x166 container inventory.
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(playerSlot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(playerSlot(inventory, col, 8 + col * 18, 142));
        loading = false;
    }

    private Slot filtered(int index, int x, int y, net.minecraft.world.item.Item item, int max) {
        return new Slot(internal, index, x, y) {
            @Override public boolean mayPlace(ItemStack candidate) { return candidate.is(item); }
            @Override public int getMaxStackSize() { return max; }
            @Override public boolean isActive() { return management; }
        };
    }
    private Slot playerSlot(Inventory inventory, int inventoryIndex, int x, int y) {
        return new Slot(inventory, inventoryIndex, x, y) {
            @Override public boolean isActive() { return management; }
            @Override public boolean mayPickup(Player player) { return inventoryIndex != compassSlot && super.mayPickup(player); }
            @Override public boolean mayPlace(ItemStack candidate) { return inventoryIndex != compassSlot && super.mayPlace(candidate); }
        };
    }
    public boolean management() { return management; }
    public UUID stackId() { return stackId; }
    public int channelLeft() { return channel.get(0); }
    public int channelTotal() { return channel.get(1); }
    public ItemStack stack() { return inventory.getItem(compassSlot); }
    public CompassMemory memory() { return stack().get(ModComponents.MEMORY.get()); }
    public boolean hasEchoCompass() { return !internal.getItem(2).isEmpty(); }
    public java.util.Optional<GlobalPos> lastDeath() { return hasEchoCompass() ? deathLocation : java.util.Optional.empty(); }

    private void saveInternal() {
        if (loading || inventory.player.level().isClientSide || !stillValid(inventory.player)) return;
        stack().set(ModComponents.MEMORY.get(), memory().withFuel(internal.getItem(0).getCount(), internal.getItem(1).getCount()));
        if (internal.getItem(2).isEmpty()) stack().remove(DataComponents.CONTAINER);
        else stack().set(DataComponents.CONTAINER,
                ItemContainerContents.fromItems(java.util.List.of(internal.getItem(2).copyWithCount(1))));
        inventory.setChanged();
        if (inventory.player instanceof ServerPlayer server)
            server.connection.send(new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, compassSlot, stack()));
    }
    @Override public boolean stillValid(Player player) {
        CompassMemory current = memory();
        return (stack().is(Items.COMPASS) || stack().is(Items.RECOVERY_COMPASS)) && current != null && current.stackId().equals(stackId);
    }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (!stillValid(player) || management && id != BUTTON_SHOW_DESTINATIONS || !management && id == BUTTON_SHOW_DESTINATIONS) return false;
        if (id == BUTTON_SHOW_DESTINATIONS) {
            saveInternal();
            if (player instanceof ServerPlayer server) dev.joaopvilela.endercompass.CompassEvents.openCompass(server, compassSlot, false);
            return true;
        }
        if (id == BUTTON_TELEPORT_ACTIVE) {
            saveInternal();
            // With no teleport fuel, Go remains useful: an installed Recovery
            // Compass switches the physical needle to the last-death position.
            if (memory().pearls() == 0 && hasEchoCompass() && player.getLastDeathLocation().isPresent()) return trackLastDeath(player);
            return TeleportChannelService.start(player, stack(), stackId);
        }
        if (id == BUTTON_TRACK_DEATH) return trackLastDeath(player);
        if (id == BUTTON_TELEPORT_DEATH) { saveInternal(); return hasEchoCompass() && TeleportChannelService.startDeath(player, stack(), stackId); }
        if (id == BUTTON_CLEAR_DEATH) return clearLastDeath(player);
        if (id >= 600) {
            boolean down = id >= 700;
            int orderIndex = down ? id - 700 : id - 600;
            CompassMemory ordered = memory();
            if (orderIndex < 0 || orderIndex >= ordered.anchors().size()) return false;
            stack().set(ModComponents.MEMORY.get(), ordered.move(ordered.anchors().get(orderIndex).id(), down ? 1 : -1));
            sync(player); return true;
        }
        CompassMemory memory = memory(); int index = id >= 100 ? id - 100 : id;
        boolean teleport = id >= 500;
        if (teleport) index = id - 500;
        if (index < 0 || index >= memory.anchors().size()) return false;
        var anchor = memory.anchors().get(index);
        CompassMemory changed = id >= 100 && id < 500 ? memory.remove(anchor.id()) : memory.select(anchor.id());
        stack().set(ModComponents.MEMORY.get(), changed);
        if (id >= 100 && id < 500 && memory.activeAnchor().filter(anchor.id()::equals).isPresent()) stack().remove(DataComponents.LODESTONE_TRACKER);
        else if (id < 100 || teleport) {
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, anchor.dimension());
            stack().set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(java.util.Optional.of(GlobalPos.of(dimension, anchor.pos())), false));
        }
        sync(player);
        return !teleport || TeleportChannelService.start(player, stack(), stackId);
    }
    private boolean trackLastDeath(Player player) {
        if (!hasEchoCompass()) return false;
        var death = player.getLastDeathLocation();
        if (death.isEmpty()) return false;
        stack().set(ModComponents.MEMORY.get(), memory().clearActive());
        stack().set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(death, false));
        sync(player);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endercompass.tracking_death"), true);
        if (player instanceof ServerPlayer server) server.closeContainer();
        return true;
    }
    private boolean clearLastDeath(Player player) {
        if (!hasEchoCompass() || player.getLastDeathLocation().isEmpty()) return false;
        player.setLastDeathLocation(java.util.Optional.empty());
        deathLocation = java.util.Optional.empty();
        stack().remove(DataComponents.LODESTONE_TRACKER);
        sync(player);
        if (player instanceof ServerPlayer server)
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(server, new dev.joaopvilela.endercompass.network.ClearDeathLocationPayload());
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endercompass.death_cleared"), true);
        if (player instanceof ServerPlayer server) server.closeContainer();
        return true;
    }
    private void sync(Player player) {
        saveInternal();
        if (player instanceof ServerPlayer server)
            server.connection.send(new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, compassSlot, stack()));
        broadcastChanges();
    }
    @Override public void clicked(int slotId, int button, net.minecraft.world.inventory.ClickType type, Player player) {
        if (!management || !stillValid(player)) return;
        if (type == net.minecraft.world.inventory.ClickType.SWAP && button == compassSlot) return;
        super.clicked(slotId, button, type, player);
        saveInternal();
    }
    @Override public ItemStack quickMoveStack(Player player, int clicked) {
        if (!management || !stillValid(player) || clicked < 0 || clicked >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(clicked); if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = slot.getItem(); ItemStack result = original.copy();
        if (clicked < INTERNAL_SLOTS) {
            if (!moveItemStackTo(original, INTERNAL_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int target = original.is(Items.ENDER_PEARL) ? 0 : original.is(Items.CHORUS_FRUIT) ? 1 : original.is(Items.RECOVERY_COMPASS) ? 2 : -1;
            if (target < 0 || !moveItemStackTo(original, target, target + 1, false)) return ItemStack.EMPTY;
        }
        if (original.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, original); saveInternal(); return result;
    }
    @Override public void removed(Player player) { saveInternal(); super.removed(player); }
}
