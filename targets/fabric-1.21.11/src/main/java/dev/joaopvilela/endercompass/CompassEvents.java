package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.component.CompassMemory;
import dev.joaopvilela.endercompass.component.AnchorData;
import dev.joaopvilela.endercompass.anchor.AnchorSavedData;
import dev.joaopvilela.endercompass.anchor.BannerLookup;
import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import dev.joaopvilela.endercompass.menu.CompassMenu;

import java.util.Optional;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;

/** Server-owned bootstrap and contextual feedback for compatible vanilla stacks. */
public final class CompassEvents {
    public static void register() {
        UseItemCallback.EVENT.register(CompassEvents::use);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> registerAnchor(player, level, hand, hit.getBlockPos()));
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level instanceof ServerLevel server && (state.is(Blocks.LODESTONE) || state.is(Blocks.RESPAWN_ANCHOR))) AnchorSavedData.get(server).remove(pos);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(CompassEvents::playerTick));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((living, source, base, taken, blocked) -> {
            if (taken > 0 && living instanceof Player player) dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(handler.player));
    }
    private static void playerTick(net.minecraft.server.level.ServerPlayer player) {
        dev.joaopvilela.endercompass.teleport.TeleportChannelService.tick(player);
        if (player.getLastDeathLocation().isEmpty()) return;
        var death = player.getLastDeathLocation().get();
        if (death.dimension() != player.level().dimension() || player.blockPosition().distSqr(death.pos()) > 9) return;
        boolean trackingDeath = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            var contents = candidate.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY);
            var tracker = candidate.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            if (contents.copyOne().is(Items.RECOVERY_COMPASS) && tracker != null
                    && tracker.target().filter(death::equals).isPresent()) {
                trackingDeath = true;
                candidate.remove(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            }
        }
        if (trackingDeath) {
            player.setLastDeathLocation(Optional.empty());
            dev.joaopvilela.endercompass.network.ModPayloads.sendClearDeath(player);
            player.displayClientMessage(Component.translatable("message.endercompass.death_reached"), true);
        }
    }
    private static boolean compatible(ItemStack stack) {
        if (stack.is(Items.COMPASS)) return true;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        return stack.is(Items.RECOVERY_COMPASS) && memory != null && memory.upgradedRecovery();
    }

    private static InteractionResult use(Player raw, Level level, InteractionHand hand) {
        ItemStack stack = raw.getItemInHand(hand);
        if (raw.isSpectator() || !compatible(stack)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(raw instanceof net.minecraft.server.level.ServerPlayer player)) return InteractionResult.PASS;
        if (stack.get(ModComponents.MEMORY.get()) == null) stack.set(ModComponents.MEMORY.get(), CompassMemory.empty(false));
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : 40;
        openCompass(player, slot, player.isShiftKeyDown());
        return InteractionResult.SUCCESS;
    }

    /** Opens the destinations screen ({@code management=false}) or the fuel screen for the Compass in {@code slot}. */
    public static void openCompass(net.minecraft.server.level.ServerPlayer player, int slot, boolean management) {
        ItemStack stack = player.getInventory().getItem(slot);
        refreshAnchors(player, stack);
        player.connection.send(new ClientboundSetPlayerInventoryPacket(slot, stack));
        player.openMenu(new ExtendedScreenHandlerFactory<CompassMenu.Opening>() {
            public Component getDisplayName() { return Component.translatable("gui.endercompass.title"); }
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory, Player ignored) { return new CompassMenu(id, inventory, slot, management); }
            public CompassMenu.Opening getScreenOpeningData(net.minecraft.server.level.ServerPlayer ignored) { return new CompassMenu.Opening(slot, management, player.getLastDeathLocation()); }
        });
    }

    private static void refreshAnchors(net.minecraft.server.level.ServerPlayer player, ItemStack stack) {
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        if (memory == null) return;
        var refreshed = new ArrayList<AnchorData>(memory.anchors().size());
        for (AnchorData anchor : memory.anchors()) {
            ServerLevel target = player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, anchor.dimension()));
            if (target == null) { refreshed.add(new AnchorData(anchor.id(), anchor.type(), anchor.dimension(), anchor.pos(), anchor.name(), anchor.bannerColor(), anchor.registeredAt(), AnchorData.Status.DIMENSION_UNAVAILABLE, anchor.knownCharges())); continue; }
            var state = target.getBlockState(anchor.pos());
            boolean physical = anchor.type() == AnchorData.Type.LODESTONE ? state.is(Blocks.LODESTONE) : state.is(Blocks.RESPAWN_ANCHOR);
            boolean identity = AnchorSavedData.get(target).matches(anchor.pos(), anchor.id());
            AnchorData.Status status = physical && identity ? AnchorData.Status.VALID : AnchorData.Status.NO_SIGNAL;
            int charges = anchor.type() == AnchorData.Type.RESPAWN_ANCHOR && physical ? state.getValue(RespawnAnchorBlock.CHARGE) : anchor.knownCharges();
            refreshed.add(new AnchorData(anchor.id(), anchor.type(), anchor.dimension(), anchor.pos(), anchor.name(), anchor.bannerColor(), anchor.registeredAt(), status, charges));
        }
        stack.set(ModComponents.MEMORY.get(), memory.withAnchors(refreshed));
    }

    private static InteractionResult registerAnchor(Player player, Level rawLevel, InteractionHand hand, BlockPos pos) {
        if (player.isSpectator() || !player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        var clickedState = rawLevel.getBlockState(pos);
        if (!compatible(stack)) {
            if (stack.is(Items.RECOVERY_COMPASS) && (clickedState.is(Blocks.LODESTONE) || clickedState.is(Blocks.RESPAWN_ANCHOR))) {

                if (!rawLevel.isClientSide()) player.displayClientMessage(Component.translatable("message.endercompass.recovery_upgrade_required"), true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        var state = rawLevel.getBlockState(pos);
        boolean lodestone = state.is(Blocks.LODESTONE);
        boolean respawn = state.is(Blocks.RESPAWN_ANCHOR);
        if (!lodestone && !respawn) return InteractionResult.PASS;
        if (rawLevel.isClientSide()) return InteractionResult.SUCCESS;
        ServerLevel level = (ServerLevel) rawLevel;

        if (respawn && (level.dimension() != Level.NETHER || state.getValue(RespawnAnchorBlock.CHARGE) == 0)) {
            player.displayClientMessage(Component.translatable("message.endercompass.anchor_uncharged"), true); return InteractionResult.SUCCESS;
        }
        var banner = BannerLookup.named(level, pos, ServerConfig.BANNER_RADIUS.get());
        if (banner.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.endercompass.banner_required"), true); return InteractionResult.SUCCESS;
        }
        CompassMemory before = Optional.ofNullable(stack.get(ModComponents.MEMORY.get())).orElseGet(() -> CompassMemory.empty(false));
        UUID id = AnchorSavedData.get(level).identity(pos);
        boolean known = before.anchors().stream().anyMatch(a -> a.id().equals(id));
        if (!known && before.anchors().size() >= ServerConfig.MAX_ANCHORS.get()) {
            player.displayClientMessage(Component.translatable("message.endercompass.full"), true); return InteractionResult.SUCCESS;
        }
        int xpCost = Math.min(5, 1 + before.anchors().size() / 2);
        if (!known && !player.hasInfiniteMaterials() && player.experienceLevel < xpCost) {
            player.displayClientMessage(Component.translatable("message.endercompass.xp_required", xpCost), true); return InteractionResult.SUCCESS;
        }
        var b = banner.get();
        AnchorData anchor = new AnchorData(id, lodestone ? AnchorData.Type.LODESTONE : AnchorData.Type.RESPAWN_ANCHOR,
                level.dimension().identifier(), pos.immutable(), b.getName().getString(), b.getBaseColor().getId(),
                level.getGameTime(), AnchorData.Status.VALID, respawn ? state.getValue(RespawnAnchorBlock.CHARGE) : -1);
        stack.set(ModComponents.MEMORY.get(), before.withAnchor(anchor, ServerConfig.MAX_ANCHORS.get()));
        dev.joaopvilela.endercompass.teleport.AnchorGlow.burst(level, pos);
        if (!known) {
            if (!player.hasInfiniteMaterials()) player.giveExperienceLevels(-xpCost);
            stack.hurtAndBreak(1, level, (net.minecraft.server.level.ServerPlayer) player, ignored -> {});
        }
        player.displayClientMessage(Component.translatable(known ? "message.endercompass.updated" : "message.endercompass.registered", anchor.name()), true);
        return InteractionResult.SUCCESS;
    }

    public static void tooltip(ItemStack stack, java.util.List<Component> lines) {
        if (!compatible(stack)) return;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        if (memory == null || memory.anchors().isEmpty()) {
            lines.add(Component.translatable("tooltip.endercompass.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable("tooltip.endercompass.destinations", memory.anchors().size(), 8));
        lines.add(Component.translatable("tooltip.endercompass.fuel", memory.pearls(), memory.chorus()));
        lines.add(Component.translatable("tooltip.endercompass.open").withStyle(ChatFormatting.DARK_GRAY));
    }
}
