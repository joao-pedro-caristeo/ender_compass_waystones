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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.Optional;
import java.util.UUID;
import java.util.ArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

/** Server-owned bootstrap and contextual feedback for compatible vanilla stacks. */
public final class CompassEvents {
    public static void register() {
        CompassEvents events = new CompassEvents();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::playerTick);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::damaged);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::logout);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::changedDimension);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::use);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::registerAnchor);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::breakAnchor);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(events::tooltip);
    }

    public void playerTick(PlayerTickEvent.Post event) {
        dev.joaopvilela.endercompass.teleport.TeleportChannelService.tick(event.player);
        if (!(event.player instanceof net.minecraft.server.level.ServerPlayer player) || player.getLastDeathLocation().isEmpty()) return;
        var death = player.getLastDeathLocation().get();
        if (death.dimension() != player.level().dimension() || player.blockPosition().distSqr(death.pos()) > 9) return;
        boolean trackingDeath = false;
        for (int slot = 0; slot <= net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND; slot++) {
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
            dev.joaopvilela.endercompass.network.ModPayloads.clearDeath(player);
            player.displayClientMessage(Component.translatable("message.endercompass.death_reached"), true);
        }
    }
    public boolean damaged(LivingDamageEvent event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof net.minecraft.world.entity.player.Player player)
            dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(player);
        return false;
    }
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) { dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(event.getEntity()); }
    public void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) { dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(event.getEntity()); }
    private static boolean compatible(ItemStack stack) {
        if (stack.is(Items.COMPASS)) return true;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        return stack.is(Items.RECOVERY_COMPASS) && memory != null && memory.upgradedRecovery();
    }

    public boolean use(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide() || !compatible(event.getItemStack())) return false;
        ItemStack stack = event.getItemStack();
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        if (memory == null) {
            stack.set(ModComponents.MEMORY.get(), CompassMemory.empty(false));
        }
        var player = (net.minecraft.server.level.ServerPlayer) event.getEntity();
        int slot = event.getHand() == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
        openCompass(player, slot, player.isShiftKeyDown());
        event.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }

    /** Opens the destinations screen ({@code management=false}) or the fuel screen for the Compass in {@code slot}. */
    public static void openCompass(net.minecraft.server.level.ServerPlayer player, int slot, boolean management) {
        ItemStack stack = player.getInventory().getItem(slot);
        refreshAnchors(player, stack);
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(-2, 0, slot, stack));
        player.openMenu(new SimpleMenuProvider((id, inventory, ignored) -> new CompassMenu(id, inventory, slot, management),
                Component.translatable("gui.endercompass.title")), buffer -> {
                    buffer.writeVarInt(slot); buffer.writeBoolean(management);
                    var death = player.getLastDeathLocation();
                    buffer.writeBoolean(death.isPresent());
                    death.ifPresent(pos -> net.minecraft.core.GlobalPos.STREAM_CODEC.encode(buffer, pos));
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

    public boolean registerAnchor(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !event.getEntity().isShiftKeyDown()) return false;
        var clickedState = event.getLevel().getBlockState(event.getPos());
        if (!compatible(event.getItemStack())) {
            if (event.getItemStack().is(Items.RECOVERY_COMPASS) && (clickedState.is(Blocks.LODESTONE) || clickedState.is(Blocks.RESPAWN_ANCHOR))) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.getEntity().displayClientMessage(Component.translatable("message.endercompass.recovery_upgrade_required"), true);
                return true;
            }
            return false;
        }
        ServerLevel level = (ServerLevel) event.getLevel();
        var pos = event.getPos();
        var state = level.getBlockState(pos);
        boolean lodestone = state.is(Blocks.LODESTONE);
        boolean respawn = state.is(Blocks.RESPAWN_ANCHOR);
        if (!lodestone && !respawn) return false;
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (respawn && (level.dimension() != Level.NETHER || state.getValue(RespawnAnchorBlock.CHARGE) == 0)) {
            event.getEntity().displayClientMessage(Component.translatable("message.endercompass.anchor_uncharged"), true); return true;
        }
        var banner = BannerLookup.named(level, pos, ServerConfig.BANNER_RADIUS.get());
        if (banner.isEmpty()) {
            event.getEntity().displayClientMessage(Component.translatable("message.endercompass.banner_required"), true); return true;
        }
        ItemStack stack = event.getItemStack();
        CompassMemory before = Optional.ofNullable(stack.get(ModComponents.MEMORY.get())).orElseGet(() -> CompassMemory.empty(false));
        UUID id = AnchorSavedData.get(level).identity(pos);
        boolean known = before.anchors().stream().anyMatch(a -> a.id().equals(id));
        if (!known && before.anchors().size() >= ServerConfig.MAX_ANCHORS.get()) {
            event.getEntity().displayClientMessage(Component.translatable("message.endercompass.full"), true); return true;
        }
        int xpCost = Math.min(5, 1 + before.anchors().size() / 2);
        if (!known && !event.getEntity().hasInfiniteMaterials() && event.getEntity().experienceLevel < xpCost) {
            event.getEntity().displayClientMessage(Component.translatable("message.endercompass.xp_required", xpCost), true); return true;
        }
        var b = banner.get();
        AnchorData anchor = new AnchorData(id, lodestone ? AnchorData.Type.LODESTONE : AnchorData.Type.RESPAWN_ANCHOR,
                level.dimension().location(), pos.immutable(), b.getName().getString(128), b.getBaseColor().getId(),
                level.getGameTime(), AnchorData.Status.VALID, respawn ? state.getValue(RespawnAnchorBlock.CHARGE) : -1);
        stack.set(ModComponents.MEMORY.get(), before.withAnchor(anchor, ServerConfig.MAX_ANCHORS.get()));
        dev.joaopvilela.endercompass.teleport.AnchorGlow.burst(level, pos);
        if (!known) {
            if (!event.getEntity().hasInfiniteMaterials()) event.getEntity().giveExperienceLevels(-xpCost);
            stack.hurtAndBreak(1, ((net.minecraft.server.level.ServerPlayer) event.getEntity()).getRandom(), (net.minecraft.server.level.ServerPlayer) event.getEntity(), () -> {});
        }
        event.getEntity().displayClientMessage(Component.translatable(known ? "message.endercompass.updated" : "message.endercompass.registered", anchor.name()), true);
        return true;
    }

    public boolean breakAnchor(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return false;
        if (event.getState().is(Blocks.LODESTONE) || event.getState().is(Blocks.RESPAWN_ANCHOR))
            AnchorSavedData.get(level).remove(event.getPos());
        return false;
    }

    public void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!compatible(stack)) return;
        CompassMemory memory = stack.get(ModComponents.MEMORY.get());
        if (memory == null || memory.anchors().isEmpty()) {
            event.getToolTip().add(Component.translatable("tooltip.endercompass.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        event.getToolTip().add(Component.translatable("tooltip.endercompass.destinations", memory.anchors().size(), 8));
        event.getToolTip().add(Component.translatable("tooltip.endercompass.fuel", memory.pearls(), memory.chorus()));
        event.getToolTip().add(Component.translatable("tooltip.endercompass.open").withStyle(ChatFormatting.DARK_GRAY));
    }
}
