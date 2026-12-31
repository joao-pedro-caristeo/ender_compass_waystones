package dev.joaopvilela.endercompass.teleport;

import dev.joaopvilela.endercompass.anchor.AnchorSavedData;
import dev.joaopvilela.endercompass.component.AnchorData;
import dev.joaopvilela.endercompass.component.CompassMemory;
import dev.joaopvilela.endercompass.registry.ModComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.entity.player.Inventory;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import dev.joaopvilela.endercompass.network.ModPayloads;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;


import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tick-driven server channel. Resources are committed only after final validation. */
public final class TeleportChannelService {
    private record Session(UUID stackId, ResourceKey<net.minecraft.world.level.Level> origin, double x, double y, double z, long finish, int total, UUID anchorId, GlobalPos death) {}
    private static final Map<UUID, Session> ACTIVE = new HashMap<>();

    public static boolean start(Player raw, ItemStack stack, UUID stackId) {
        if (!(raw instanceof ServerPlayer player) || ACTIVE.containsKey(player.getUUID()) || player.isPassenger()) return false;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        if (memory == null || memory.activeAnchor().isEmpty()) return fail(player, "message.endercompass.no_active");
        AnchorData anchor = memory.anchors().stream().filter(a -> a.id().equals(memory.activeAnchor().get())).findFirst().orElse(null);
        if (anchor == null) return false;
        boolean cross = !anchor.dimension().equals(player.level().dimension().location());
        if (memory.pearls() < 1 || cross && memory.chorus() < 8) return fail(player, "message.endercompass.fuel_missing");
        if (stack.getMaxDamage() - stack.getDamageValue() < (cross ? 4 : 1)) return fail(player, "message.endercompass.durability_missing");
        if (player.getCooldowns().isOnCooldown(stack)) return fail(player, "message.endercompass.cooldown");
        ACTIVE.put(player.getUUID(), new Session(stackId, player.level().dimension(), player.getX(), player.getY(), player.getZ(), player.level().getGameTime() + (cross ? 100 : 60), cross ? 100 : 60, anchor.id(), null));
        player.displayClientMessage(Component.translatable("message.endercompass.channeling"), true); return true;
    }
    public static boolean startDeath(Player raw, ItemStack stack, UUID stackId) {
        if (!(raw instanceof ServerPlayer player) || ACTIVE.containsKey(player.getUUID()) || player.getLastDeathLocation().isEmpty() || player.isPassenger() || !hasEcho(stack)) return false;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get()); if (memory == null) return false;
        GlobalPos destination = player.getLastDeathLocation().get();
        boolean cross = destination.dimension() != player.level().dimension();
        if (memory.pearls() < 1 || cross && memory.chorus() < 8) return fail(player, "message.endercompass.fuel_missing");
        if (stack.getMaxDamage() - stack.getDamageValue() < (cross ? 4 : 1)) return fail(player, "message.endercompass.durability_missing");
        if (player.getCooldowns().isOnCooldown(stack)) return fail(player, "message.endercompass.cooldown");
        ACTIVE.put(player.getUUID(), new Session(stackId, player.level().dimension(), player.getX(), player.getY(), player.getZ(), player.level().getGameTime() + (cross ? 100 : 60), cross ? 100 : 60, null, destination));
        player.displayClientMessage(Component.translatable("message.endercompass.channeling"), true); return true;
    }
    public static void tick(Player raw) {
        if (!(raw instanceof ServerPlayer player)) return;
        AnchorGlow.hold(player);
        Session session = ACTIVE.get(player.getUUID()); if (session == null) return;
        // The channel runs inside the Compass screen: closing it (Esc) cancels.
        if (!(player.containerMenu instanceof dev.joaopvilela.endercompass.menu.CompassMenu menu) || !menu.stackId().equals(session.stackId())) { cancel(player); return; }
        ItemStack stack = find(player, session.stackId());
        if (!player.isAlive() || stack.isEmpty() || player.level().dimension() != session.origin()
                || player.isPassenger() || player.distanceToSqr(session.x(), session.y(), session.z()) > 4.0) { cancel(player); return; }
        if (player.level().getGameTime() % 10 == 0) player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_AMBIENT, SoundSource.PLAYERS, .35f, 1.3f);
        if (player.level().getGameTime() >= session.finish()) { ACTIVE.remove(player.getUUID()); complete(player, stack, session); }
    }
    private static void complete(ServerPlayer player, ItemStack stack, Session session) {
        if (player.containerMenu instanceof dev.joaopvilela.endercompass.menu.CompassMenu) player.closeContainer();
        if (player.containerMenu instanceof CompassMenu) player.closeContainer();
        if (player.getCooldowns().isOnCooldown(stack)) return;
        if (session.death() != null) { completeDeath(player, stack, session.death()); return; }
        CompassMemory memory = stack.get(ModComponents.MEMORY.get()); if (memory == null || !memory.activeAnchor().filter(session.anchorId()::equals).isPresent()) return;
        AnchorData anchor = memory.anchors().stream().filter(a -> a.id().equals(session.anchorId())).findFirst().orElse(null); if (anchor == null) return;
        ServerLevel destination = player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, anchor.dimension()));
        if (destination == null) { fail(player, "message.endercompass.signal_lost"); return; }
        var state = destination.getBlockState(anchor.pos());
        boolean physical = anchor.type() == AnchorData.Type.LODESTONE ? state.is(Blocks.LODESTONE) : state.is(Blocks.RESPAWN_ANCHOR);
        if (!physical || !AnchorSavedData.get(destination).matches(anchor.pos(), anchor.id())) { fail(player, "message.endercompass.signal_lost"); return; }
        if (anchor.type() == AnchorData.Type.RESPAWN_ANCHOR && state.getValue(RespawnAnchorBlock.CHARGE) == 0) { fail(player, "message.endercompass.anchor_uncharged"); return; }
        boolean cross = destination != player.level(); int wear = cross ? 4 : 1;
        if (memory.pearls() < 1 || cross && memory.chorus() < 8 || stack.getMaxDamage() - stack.getDamageValue() < wear) return;
        var safe = SafeArrivalService.find(destination, anchor.pos(), 4); if (safe.isEmpty()) { fail(player, "message.endercompass.unsafe"); return; }
        var pos = safe.get();
        if (!player.teleportTo(destination, pos.getX() + .5, pos.getY(), pos.getZ() + .5,
                java.util.Set.of(), player.getYRot(), player.getXRot(), false)) return;
        int chargesAfter = anchor.type() == AnchorData.Type.RESPAWN_ANCHOR ? state.getValue(RespawnAnchorBlock.CHARGE) - 1 : -1;
        if (anchor.type() == AnchorData.Type.RESPAWN_ANCHOR) destination.setBlock(anchor.pos(), state.setValue(RespawnAnchorBlock.CHARGE, chargesAfter), 3);
        CompassMemory consumed = memory.withFuel(memory.pearls() - 1, memory.chorus() - (cross ? 8 : 0));
        if (chargesAfter >= 0) consumed = consumed.withKnownCharges(anchor.id(), chargesAfter);
        stack.set(ModComponents.MEMORY.get(), consumed);
        var cooldown = player.getCooldowns().getCooldownGroup(stack);
        stack.hurtAndBreak(wear, player.serverLevel(), player, ignored -> {});
        player.hurtServer(player.serverLevel(), player.damageSources().fall(), 5.0f); player.getCooldowns().addCooldown(cooldown, cross ? 600 : 200);
        destination.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
    }
    private static void completeDeath(ServerPlayer player, ItemStack stack, GlobalPos expectedDeath) {
        var death = player.getLastDeathLocation();
        if (!hasEcho(stack) || death.filter(expectedDeath::equals).isEmpty()) return;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get()); if (memory == null) return;
        ServerLevel destination = player.level().getServer().getLevel(death.get().dimension()); if (destination == null) return;
        boolean cross = destination != player.level(); int wear = cross ? 4 : 1;
        if (memory.pearls() < 1 || cross && memory.chorus() < 8 || stack.getMaxDamage() - stack.getDamageValue() < wear) return;
        var safe = SafeArrivalService.find(destination, death.get().pos(), 4); if (safe.isEmpty()) { fail(player, "message.endercompass.unsafe"); return; }
        var pos = safe.get();
        if (!player.teleportTo(destination, pos.getX() + .5, pos.getY(), pos.getZ() + .5,
                java.util.Set.of(), player.getYRot(), player.getXRot(), false)) return;
        stack.set(ModComponents.MEMORY.get(), memory.withFuel(memory.pearls() - 1, memory.chorus() - (cross ? 8 : 0)));
        var cooldown = player.getCooldowns().getCooldownGroup(stack);
        stack.hurtAndBreak(wear, player.serverLevel(), player, ignored -> {});
        player.setLastDeathLocation(java.util.Optional.empty()); stack.remove(DataComponents.LODESTONE_TRACKER);
        ModPayloads.clearDeath(player);
        player.hurtServer(player.serverLevel(), player.damageSources().fall(), 5); player.getCooldowns().addCooldown(cooldown, cross ? 600 : 200);
    }
    private static boolean hasEcho(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne().is(Items.RECOVERY_COMPASS);
    }
    private static ItemStack find(ServerPlayer player, UUID id) {
        for (int slot = 0; slot <= Inventory.SLOT_OFFHAND; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            CompassMemory memory = stack.get(ModComponents.MEMORY.get());
            if (memory != null && memory.stackId().equals(id)) return stack;
        }
        return ItemStack.EMPTY;
    }
    /** Ticks left in the player's channel, 0 when none. */
    public static int remaining(Player player) {
        Session s = ACTIVE.get(player.getUUID());
        return s == null ? 0 : (int) Math.max(1, s.finish() - player.level().getGameTime());
    }
    public static int total(Player player) { Session s = ACTIVE.get(player.getUUID()); return s == null ? 0 : s.total(); }
    private static void cancel(ServerPlayer p) {
        ACTIVE.remove(p.getUUID());
        if (p.containerMenu instanceof dev.joaopvilela.endercompass.menu.CompassMenu) p.closeContainer();
        p.displayClientMessage(Component.translatable("message.endercompass.cancelled"), true); }
    public static void cancel(Player player) { if (player instanceof ServerPlayer server && ACTIVE.containsKey(server.getUUID())) cancel(server); }
    private static boolean fail(ServerPlayer p, String key) { p.displayClientMessage(Component.translatable(key), true); return false; }
    private TeleportChannelService() {}
}
