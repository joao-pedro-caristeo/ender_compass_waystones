package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.anchor.AnchorSavedData;
import dev.joaopvilela.endercompass.anchor.BannerLookup;
import dev.joaopvilela.endercompass.component.AnchorData;
import dev.joaopvilela.endercompass.component.CompassMemory;
import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import dev.joaopvilela.endercompass.network.ModPayloads;
import dev.joaopvilela.endercompass.registry.ModComponents;
import dev.joaopvilela.endercompass.teleport.TeleportChannelService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Loader-neutral, server-owned compass actions for the legacy NBT representation. */
public final class CompassService {
    private CompassService() {}

    public static boolean compatible(ItemStack stack) {
        if (stack.is(Items.COMPASS)) return true;
        CompassMemory memory = ModComponents.memory(stack);
        return stack.is(Items.AIR) && memory != null && memory.upgradedRecovery();
    }

    public static boolean handlesBlock(Player player, InteractionHand hand, BlockPos pos) {
        if (!player.isShiftKeyDown()) return false;
        BlockState state = player.level.getBlockState(pos);
        ItemStack stack = player.getItemInHand(hand);
        return (state.is(Blocks.LODESTONE) || state.is(Blocks.RESPAWN_ANCHOR)) &&
                (compatible(stack) || stack.is(Items.AIR));
    }

    public static void tick(ServerPlayer player) {
        dev.joaopvilela.endercompass.Compat.watch(player); if (player.isDeadOrDying()) return;
        TeleportChannelService.tick(player);
        var death = dev.joaopvilela.endercompass.Compat.death(player);
        if (death.isEmpty() || death.get().dimension() != player.level.dimension() ||
                player.blockPosition().distSqr(death.get().pos()) > 9) return;
        boolean tracking = false;
        var candidates = new ArrayList<ItemStack>(player.getInventory().items);
        candidates.add(player.getOffhandItem());
        for (ItemStack stack : candidates) {
            if (true &&
                    ModComponents.target(stack).filter(death.get()::equals).isPresent()) {
                ModComponents.clearTracker(stack);
                tracking = true;
            }
        }
        if (tracking) {
            dev.joaopvilela.endercompass.Compat.setDeath(player, Optional.empty());
            ModPayloads.clearDeath(player);
            player.getInventory().setChanged();
            player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr("message.endercompass.death_reached"), true);
        }
    }

    /** Legacy worlds can contain stacked vanilla compasses created before the mod was installed. */
    private static void isolateCompass(ServerPlayer player, ItemStack stack) {
        if (stack.getCount() <= 1) return;
        int extras = stack.getCount() - 1;
        stack.setCount(1);
        // Upgraded fuel and identity must not be copied to the excess vanilla compasses.
        for (int i = 0; i < extras; i++) {
            ItemStack other = new ItemStack(stack.getItem());
            if (!player.getInventory().add(other)) player.drop(other, false);
        }
        player.getInventory().setChanged();
    }

    public static boolean use(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!compatible(stack)) return false;
        isolateCompass(player, stack);
        if (ModComponents.memory(stack) == null) ModComponents.setMemory(stack, CompassMemory.empty(false));
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
        openCompass(player, slot, player.isShiftKeyDown());
        return true;
    }

    public static void openCompass(ServerPlayer player, int slot, boolean management) {
        if (slot < 0 || (slot > 8 && slot != 40)) return;
        ItemStack stack = player.getInventory().getItem(slot);
        if (!compatible(stack) || ModComponents.memory(stack) == null) return;
        refreshAnchors(player, stack);
        player.connection.send(new ClientboundContainerSetSlotPacket(
                ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, slot, stack));
        Platform.openMenu(player, new SimpleMenuProvider((id, inventory, ignored) -> new CompassMenu(id, inventory, slot, management),
                dev.joaopvilela.endercompass.Compat.tr("gui.endercompass.title")), buffer -> {
            buffer.writeVarInt(slot);
            buffer.writeBoolean(management);
            var death = dev.joaopvilela.endercompass.Compat.death(player);
            buffer.writeBoolean(death.isPresent());
            death.ifPresent(pos -> dev.joaopvilela.endercompass.Compat.writePos(buffer, pos));
        });
    }

    private static void refreshAnchors(ServerPlayer player, ItemStack stack) {
        CompassMemory memory = ModComponents.memory(stack);
        if (memory == null) return;
        var refreshed = new ArrayList<AnchorData>(memory.anchors().size());
        for (AnchorData anchor : memory.anchors()) {
            ServerLevel target = player.server.getLevel(ResourceKey.create(Registry.DIMENSION_REGISTRY, anchor.dimension()));
            if (target == null) {
                refreshed.add(new AnchorData(anchor.id(), anchor.type(), anchor.dimension(), anchor.pos(), anchor.name(),
                        anchor.bannerColor(), anchor.registeredAt(), AnchorData.Status.DIMENSION_UNAVAILABLE, anchor.knownCharges()));
                continue;
            }
            var state = target.getBlockState(anchor.pos());
            boolean physical = anchor.type() == AnchorData.Type.LODESTONE ? state.is(Blocks.LODESTONE) : state.is(Blocks.RESPAWN_ANCHOR);
            boolean identity = AnchorSavedData.get(target).matches(anchor.pos(), anchor.id());
            AnchorData.Status status = physical && identity ? AnchorData.Status.VALID : AnchorData.Status.NO_SIGNAL;
            int charges = anchor.type() == AnchorData.Type.RESPAWN_ANCHOR && physical ?
                    state.getValue(RespawnAnchorBlock.CHARGE) : anchor.knownCharges();
            refreshed.add(new AnchorData(anchor.id(), anchor.type(), anchor.dimension(), anchor.pos(), anchor.name(),
                    anchor.bannerColor(), anchor.registeredAt(), status, charges));
        }
        ModComponents.setMemory(stack, memory.withAnchors(refreshed));
    }

    public static boolean registerAnchor(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        if (!handlesBlock(player, hand, pos)) return false;
        ItemStack stack = player.getItemInHand(hand);
        if (!compatible(stack)) {
            player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr("message.endercompass.recovery_upgrade_required"), true);
            return true;
        }
        ServerLevel level = player.getLevel();
        var state = level.getBlockState(pos);
        boolean respawn = state.is(Blocks.RESPAWN_ANCHOR);
        if (respawn && (level.dimension() != Level.NETHER || state.getValue(RespawnAnchorBlock.CHARGE) == 0)) {
            player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr("message.endercompass.anchor_uncharged"), true);
            return true;
        }
        var banner = BannerLookup.named(level, pos, ServerConfig.BANNER_RADIUS.get());
        if (banner.isEmpty()) {
            player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr("message.endercompass.banner_required"), true);
            return true;
        }
        isolateCompass(player, stack);
        CompassMemory before = Optional.ofNullable(ModComponents.memory(stack)).orElseGet(() -> CompassMemory.empty(false));
        UUID id = AnchorSavedData.get(level).identity(pos);
        boolean known = before.anchors().stream().anyMatch(a -> a.id().equals(id));
        if (!known && before.anchors().size() >= ServerConfig.MAX_ANCHORS.get()) {
            player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr("message.endercompass.full"), true);
            return true;
        }
        int xpCost = Math.min(5, 1 + before.anchors().size() / 2);
        if (!known && !player.isCreative() && player.experienceLevel < xpCost) {
            player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr("message.endercompass.xp_required", xpCost), true);
            return true;
        }
        var b = banner.get();
        String name = b.getName().getString();
        if (name.length() > 128) name = name.substring(0, 128);
        AnchorData anchor = new AnchorData(id, respawn ? AnchorData.Type.RESPAWN_ANCHOR : AnchorData.Type.LODESTONE,
                level.dimension().location(), pos.immutable(), name, b.getBaseColor().getId(),
                level.getGameTime(), AnchorData.Status.VALID, respawn ? state.getValue(RespawnAnchorBlock.CHARGE) : -1);
        ModComponents.setMemory(stack, before.withAnchor(anchor, ServerConfig.MAX_ANCHORS.get()));
        dev.joaopvilela.endercompass.teleport.AnchorGlow.burst(level, pos);
        if (!known) {
            if (!player.isCreative()) player.giveExperienceLevels(-xpCost);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        player.getInventory().setChanged();
        player.displayClientMessage(dev.joaopvilela.endercompass.Compat.tr(known ? "message.endercompass.updated" : "message.endercompass.registered", anchor.name()), true);
        return true;
    }

    public static void breakAnchor(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.LODESTONE) || state.is(Blocks.RESPAWN_ANCHOR))
            AnchorSavedData.get(level).remove(pos);
    }

    public static void tooltip(ItemStack stack, List<Component> lines) {
        if (!compatible(stack)) return;
        CompassMemory memory = ModComponents.memory(stack);
        if (memory == null || memory.anchors().isEmpty()) {
            lines.add(dev.joaopvilela.endercompass.Compat.tr("tooltip.endercompass.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(dev.joaopvilela.endercompass.Compat.tr("tooltip.endercompass.destinations", memory.anchors().size(), 8));
        lines.add(dev.joaopvilela.endercompass.Compat.tr("tooltip.endercompass.fuel", memory.pearls(), memory.chorus()));
        lines.add(dev.joaopvilela.endercompass.Compat.tr("tooltip.endercompass.open").withStyle(ChatFormatting.DARK_GRAY));
    }
}
