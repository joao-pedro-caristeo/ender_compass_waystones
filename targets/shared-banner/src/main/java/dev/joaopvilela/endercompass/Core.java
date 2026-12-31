package dev.joaopvilela.endercompass;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server rules shared by Forge and Fabric: named Banners, the menu, deaths and the teleport channel. */
public final class Core {
    public static boolean isCompass(ItemStack stack) { return !stack.isEmpty() && stack.getItem() == Items.COMPASS; }

    // Version bridges (1.14 and 1.15 name these differently).
    public static double x(Entity e) { return e.getX(); }
    public static double y(Entity e) { return e.getY(); }
    public static double z(Entity e) { return e.getZ(); }
    public static boolean sneaking(Player p) { return p.isShiftKeyDown(); }

    static void say(Player player, String key, Object... args) { player.displayClientMessage(new TranslatableComponent(key, args), true); }

    static BannerBlockEntity namedBanner(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof BannerBlockEntity && ((BannerBlockEntity) be).hasCustomName() ? (BannerBlockEntity) be : null;
    }

    static String bannerName(BannerBlockEntity banner) { return banner.getCustomName().getString(); }

    static ServerLevel level(ServerPlayer player, int dim) {
        DimensionType type = DimensionType.getById(dim);
        return type == null || player.getServer() == null ? null : player.getServer().getLevel(type);
    }

    static int dim(Entity entity) { return entity.dimension.getId(); }

    static void refresh(ServerPlayer player, ItemStack stack) {
        List<Memory.Anchor> anchors = Memory.anchors(stack);
        for (Memory.Anchor a : anchors) {
            ServerLevel l = level(player, a.dim);
            if (l == null) { a.status = Memory.DIMENSION_UNAVAILABLE; continue; }
            BannerBlockEntity banner = namedBanner(l, a.pos);
            a.status = banner != null && bannerName(banner).equals(a.name) ? Memory.VALID : Memory.NO_SIGNAL;
        }
        Memory.setAnchors(stack, anchors);
        Memory.setDeath(stack, Deaths.get(player));
    }

    public static void open(ServerPlayer player, int slot, boolean management) {
        ItemStack stack = player.inventory.getItem(slot);
        if (!isCompass(stack)) return;
        Memory.root(stack);
        refresh(player, stack);
        Platform.INSTANCE.openMenu(player, slot, management);
    }

    // ------------------------------------------------------------------ hooks called by the loaders

    /** Shift + right-click on a Banner with a Compass. Returns true when the click is ours (cancel it). */
    public static boolean useOnBlock(Player player, InteractionHand hand, BlockPos pos) {
        ItemStack stack = player.getItemInHand(hand);
        if (!sneaking(player) || !isCompass(stack)) return false;
        Level level = player.level;
        if (!(level.getBlockEntity(pos) instanceof BannerBlockEntity)) return false;
        if (level.isClientSide) return true;
        BannerBlockEntity banner = namedBanner(level, pos);
        if (banner == null) { say(player, "message.endercompass.banner_name_required"); return true; }
        List<Memory.Anchor> anchors = Memory.anchors(stack);
        int dim = dim(player);
        UUID id = Memory.anchorId(dim, pos);
        int existing = -1;
        for (int i = 0; i < anchors.size(); i++) if (anchors.get(i).id.equals(id)) existing = i;
        if (existing < 0 && anchors.size() >= Memory.MAX_ANCHORS) { say(player, "message.endercompass.full"); return true; }
        int xp = Math.min(5, 1 + anchors.size() / 2);
        boolean creative = player.abilities.instabuild;
        if (existing < 0 && !creative && player.experienceLevel < xp) { say(player, "message.endercompass.xp_required", xp); return true; }
        BlockState state = level.getBlockState(pos);
        Memory.Anchor anchor = new Memory.Anchor(id, dim, pos.immutable(), bannerName(banner), banner.getBaseColor(() -> state).getId(), Memory.VALID);
        if (existing >= 0) anchors.set(existing, anchor); else anchors.add(anchor);
        Memory.setAnchors(stack, anchors);
        glowBurst((ServerLevel) level, pos);
        if (existing < 0) {
            if (!creative) player.giveExperienceLevels(-xp);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        say(player, existing >= 0 ? "message.endercompass.updated" : "message.endercompass.registered", anchor.name);
        return true;
    }

    /** Right-click with a Compass: opens the menu (shift opens the fuel screen). Returns true when handled. */
    public static boolean use(Player player, InteractionHand hand) {
        if (!isCompass(player.getItemInHand(hand))) return false;
        if (player instanceof ServerPlayer) {
            ServerPlayer server = (ServerPlayer) player;
            open(server, hand == InteractionHand.MAIN_HAND ? server.inventory.selected : 40, sneaking(player));
        }
        return true;
    }

    public static void hurt(Player player, float amount) {
        if (amount > 0 && player instanceof ServerPlayer) cancel((ServerPlayer) player, true);
    }

    public static void tick(ServerPlayer player) {
        Deaths.watch(player);
        if (!player.isAlive()) return;
        glowHold(player);
        tickChannel(player);
        int[] death = Deaths.get(player);
        if (death == null || death[0] != dim(player) || player.distanceToSqr(death[1] + .5, death[2], death[3] + .5) > 9) return;
        boolean tracking = false;
        for (int i = 0; i < player.inventory.getContainerSize(); i++) {
            ItemStack s = player.inventory.getItem(i);
            if (isCompass(s) && Memory.trackingDeath(s)) { Memory.setTrackingDeath(s, false); Memory.setDeath(s, null); tracking = true; }
        }
        if (tracking) { Deaths.clear(player); say(player, "message.endercompass.death_reached"); }
    }

    public static void tooltip(ItemStack stack, List<Component> lines) {
        if (!isCompass(stack)) return;
        if (!Memory.has(stack) || Memory.anchors(stack).isEmpty()) {
            lines.add(new TranslatableComponent("tooltip.endercompass.empty_banner").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(new TranslatableComponent("tooltip.endercompass.destinations", Memory.anchors(stack).size(), Memory.MAX_ANCHORS));
        lines.add(new TranslatableComponent("tooltip.endercompass.fuel", Memory.pearls(stack), Memory.chorus(stack)));
        lines.add(new TranslatableComponent("tooltip.endercompass.open").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Server side: one button press from the menu. */
    public static void button(ServerPlayer player, int id) {
        if (player.containerMenu instanceof CompassMenu) ((CompassMenu) player.containerMenu).button(player, id);
    }

    // ------------------------------------------------------------------ destination glow

    /** The moment a Banner is saved: enchantment glyphs and sparkles, like an enchanting table. */
    static void glowBurst(ServerLevel level, BlockPos pos) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 70, 0, 0, 0, 1.2);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 16, .4, .4, .4, .02);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1f, 1.2f);
    }

    /** While a player holds the Compass, its active Banner keeps a faint glow. */
    static void glowHold(ServerPlayer player) {
        if (player.tickCount % 10 != 0) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!isCompass(stack) || !Memory.has(stack)) continue;
            Memory.Anchor a = find(stack, Memory.active(stack));
            if (a == null || a.dim != dim(player)) continue;
            BlockPos pos = a.pos;
            if (player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 48 * 48) continue;
            ServerLevel level = (ServerLevel) player.level;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 4, 0, 0, 0, 1.0);
            if (player.tickCount % 40 == 0) level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 1, .35, .35, .35, .01);
            return;
        }
    }

    // ------------------------------------------------------------------ teleport channel

    private static final class Session {
        final UUID stack; final int dim; final double x, y, z; final long finish; final int total; final UUID anchor; final boolean death;
        Session(UUID stack, int dim, double x, double y, double z, long finish, int total, UUID anchor, boolean death) {
            this.stack = stack; this.dim = dim; this.x = x; this.y = y; this.z = z; this.finish = finish; this.total = total; this.anchor = anchor; this.death = death;
        }
    }

    private static final Map<UUID, Session> ACTIVE = new HashMap<>();

    /** Translation key explaining why a teleport can't start, or null when it can. */
    static String blocker(Player player, ItemStack stack, int targetDim) {
        boolean cross = targetDim != dim(player);
        if (Memory.pearls(stack) < 1) return "gui.endercompass.need_pearl";
        if (cross && Memory.chorus(stack) < 8) return "gui.endercompass.need_chorus";
        if (stack.getMaxDamage() - stack.getDamageValue() < (cross ? 4 : 1)) return "message.endercompass.durability_missing";
        if (player.getCooldowns().isOnCooldown(Items.COMPASS)) return "message.endercompass.cooldown";
        return null;
    }

    static void start(ServerPlayer player, ItemStack stack, UUID anchor, boolean death) {
        if (ACTIVE.containsKey(player.getUUID()) || player.isPassenger()) return;
        int targetDim;
        if (death) {
            int[] d = Deaths.get(player);
            if (d == null) return;
            targetDim = d[0];
        } else {
            Memory.Anchor a = find(stack, anchor);
            if (a == null) return;
            if (a.status != Memory.VALID) { say(player, "message.endercompass.signal_lost"); return; }
            targetDim = a.dim;
        }
        String blocked = blocker(player, stack, targetDim);
        if (blocked != null) { say(player, blocked, Memory.chorus(stack)); return; }
        int total = targetDim != dim(player) ? 100 : 60;
        long finish = player.level.getGameTime() + total;
        ACTIVE.put(player.getUUID(), new Session(Memory.stackId(stack), dim(player), x(player), y(player), z(player), finish, total, anchor, death));
        say(player, "message.endercompass.channeling");
    }

    static Memory.Anchor find(ItemStack stack, UUID id) {
        if (id == null) return null;
        for (Memory.Anchor a : Memory.anchors(stack)) if (a.id.equals(id)) return a;
        return null;
    }

    private static ItemStack stackById(ServerPlayer player, UUID id) {
        for (int i = 0; i < player.inventory.getContainerSize(); i++) {
            ItemStack s = player.inventory.getItem(i);
            if (isCompass(s) && Memory.has(s) && id.equals(Memory.stackId(s))) return s;
        }
        return ItemStack.EMPTY;
    }

    static void cancel(ServerPlayer player, boolean tell) {
        if (ACTIVE.remove(player.getUUID()) == null) return;
        if (player.containerMenu instanceof CompassMenu) player.closeContainer();
        if (tell) say(player, "message.endercompass.cancelled");
    }

    /** Ticks left in the player's channel, 0 when none. */
    public static int remaining(Player player) {
        Session s = ACTIVE.get(player.getUUID());
        return s == null ? 0 : (int) Math.max(1, s.finish - player.level.getGameTime());
    }
    public static int total(Player player) { Session s = ACTIVE.get(player.getUUID()); return s == null ? 0 : s.total; }

    private static void tickChannel(ServerPlayer player) {
        Session s = ACTIVE.get(player.getUUID());
        if (s == null) return;
        // The channel runs inside the Compass screen: closing it (Esc) cancels.
        if (!(player.containerMenu instanceof CompassMenu) || !s.stack.equals(((CompassMenu) player.containerMenu).stackId())) { cancel(player, true); return; }
        ItemStack stack = stackById(player, s.stack);
        long now = player.level.getGameTime();
        if (player.isPassenger() || stack.isEmpty() || dim(player) != s.dim || now > s.finish + 40
                || player.distanceToSqr(s.x, s.y, s.z) > 4.0) { cancel(player, true); return; }
        if (now % 10 == 0) player.level.playSound(null, new BlockPos(x(player), y(player), z(player)), SoundEvents.ENDERMAN_AMBIENT, SoundSource.PLAYERS, .35f, 1.3f);
        if (now >= s.finish) { ACTIVE.remove(player.getUUID()); complete(player, stack, s); }
    }

    private static void complete(ServerPlayer player, ItemStack stack, Session s) {
        if (player.containerMenu instanceof CompassMenu) player.closeContainer();
        int dim; BlockPos target;
        if (s.death) {
            int[] d = Deaths.get(player);
            if (d == null) return;
            dim = d[0]; target = new BlockPos(d[1], d[2], d[3]);
        } else {
            Memory.Anchor a = find(stack, s.anchor);
            if (a == null) return;
            ServerLevel l = level(player, a.dim);
            BannerBlockEntity banner = l == null ? null : namedBanner(l, a.pos);
            if (banner == null || !bannerName(banner).equals(a.name)) { say(player, "message.endercompass.signal_lost"); return; }
            dim = a.dim; target = a.pos;
        }
        String blocked = blocker(player, stack, dim);
        if (blocked != null) { say(player, blocked, Memory.chorus(stack)); return; }
        ServerLevel destination = level(player, dim);
        if (destination == null) { say(player, "message.endercompass.signal_lost"); return; }
        BlockPos safe = safeArrival(destination, target, 4);
        if (safe == null) { say(player, "message.endercompass.unsafe"); return; }
        boolean cross = dim != dim(player);
        Memory.setFuel(stack, Memory.pearls(stack) - 1, Memory.chorus(stack) - (cross ? 8 : 0));
        stack.hurtAndBreak(cross ? 4 : 1, player, p -> {});
        player.teleportTo(destination, safe.getX() + .5, safe.getY(), safe.getZ() + .5, player.yRot, player.xRot);
        if (s.death) {
            Deaths.clear(player);
            for (int i = 0; i < player.inventory.getContainerSize(); i++) {
                ItemStack c = player.inventory.getItem(i);
                if (isCompass(c) && Memory.has(c)) { Memory.setTrackingDeath(c, false); Memory.setDeath(c, null); }
            }
        }
        player.hurt(DamageSource.FALL, 5.0f);
        player.getCooldowns().addCooldown(Items.COMPASS, cross ? 600 : 200);
        destination.playSound(null, safe, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
    }

    static BlockPos safeArrival(Level level, BlockPos anchor, int radius) {
        for (int y = 1; y <= 3; y++) for (int r = 0; r <= radius; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockPos feet = anchor.offset(x, y - 1, z);
            if (safe(level, feet)) return feet;
        }
        return null;
    }

    private static boolean safe(Level level, BlockPos feet) {
        BlockState floor = level.getBlockState(feet.below()), body = level.getBlockState(feet), head = level.getBlockState(feet.above());
        if (floor.getCollisionShape(level, feet.below()).isEmpty()) return false;
        if (!body.getCollisionShape(level, feet).isEmpty() || !head.getCollisionShape(level, feet.above()).isEmpty()) return false;
        if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.above()).isEmpty()) return false;
        return floor.getBlock() != Blocks.MAGMA_BLOCK && floor.getBlock() != Blocks.CACTUS && body.getBlock() != Blocks.FIRE;
    }

    private Core() {}
}
