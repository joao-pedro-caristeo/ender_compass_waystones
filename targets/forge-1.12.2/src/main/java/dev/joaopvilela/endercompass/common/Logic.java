package dev.joaopvilela.endercompass.common;

import dev.joaopvilela.endercompass.EnderCompass;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server rules: register named Banners, open the menu, record deaths and run the teleport channel. */
public final class Logic {
    private static final String DEATH = "endercompass_death";

    // ------------------------------------------------------------------ helpers

    public static boolean isCompass(ItemStack stack) { return !stack.isEmpty() && stack.getItem() == Items.COMPASS; }

    static void say(EntityPlayer player, String key, Object... args) { player.sendStatusMessage(new TextComponentTranslation(key, args), true); }

    private static NBTTagCompound persisted(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** {dim, x, y, z} of the last death, tracked by the mod itself (no Recovery Compass below 1.19). */
    public static int[] lastDeath(EntityPlayer player) {
        NBTTagCompound p = persisted(player);
        return p.hasKey(DEATH, 11) ? p.getIntArray(DEATH) : null;
    }

    static void clearDeath(EntityPlayer player) { persisted(player).removeTag(DEATH); }

    static TileEntityBanner namedBanner(World world, BlockPos pos) {
        TileEntity te = world.getTileEntity(pos);
        return te instanceof TileEntityBanner && ((TileEntityBanner) te).hasCustomName() ? (TileEntityBanner) te : null;
    }

    static int bannerColor(TileEntityBanner banner) { return ItemBanner.getBaseColor(banner.getItem()).getMetadata(); }

    static WorldServer world(EntityPlayerMP player, int dim) {
        try { return player.getServer() == null ? null : player.getServer().getWorld(dim); } catch (RuntimeException e) { return null; }
    }

    static void refresh(EntityPlayerMP player, ItemStack stack) {
        List<Memory.Anchor> anchors = Memory.anchors(stack);
        for (Memory.Anchor a : anchors) {
            WorldServer w = world(player, a.dim);
            if (w == null) { a.status = Memory.DIMENSION_UNAVAILABLE; continue; }
            TileEntityBanner banner = namedBanner(w, a.pos);
            a.status = banner != null && banner.getName().equals(a.name) ? Memory.VALID : Memory.NO_SIGNAL;
        }
        Memory.setAnchors(stack, anchors);
        Memory.setDeath(stack, lastDeath(player));
    }

    public static void open(EntityPlayerMP player, int slot, boolean management) {
        ItemStack stack = player.inventory.getStackInSlot(slot);
        if (!isCompass(stack)) return;
        Memory.root(stack);
        refresh(player, stack);
        player.openGui(EnderCompass.INSTANCE, 0, player.world, slot, management ? 1 : 0, 0);
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.isSneaking() || !isCompass(event.getItemStack())) return;
        World world = event.getWorld();
        TileEntity te = world.getTileEntity(event.getPos());
        if (!(te instanceof TileEntityBanner)) return;
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (world.isRemote) return;
        TileEntityBanner banner = (TileEntityBanner) te;
        if (!banner.hasCustomName()) { say(player, "message.endercompass.banner_name_required"); return; }
        ItemStack stack = event.getItemStack();
        List<Memory.Anchor> anchors = Memory.anchors(stack);
        int dim = world.provider.getDimension();
        UUID id = Memory.anchorId(dim, event.getPos());
        int existing = -1;
        for (int i = 0; i < anchors.size(); i++) if (anchors.get(i).id.equals(id)) existing = i;
        int limit = EnderCompass.Settings.maxAnchors;
        if (existing < 0 && anchors.size() >= limit) { say(player, "message.endercompass.full"); return; }
        int xp = Math.min(5, 1 + anchors.size() / 2);
        if (existing < 0 && !player.capabilities.isCreativeMode && player.experienceLevel < xp) { say(player, "message.endercompass.xp_required", xp); return; }
        Memory.Anchor anchor = new Memory.Anchor(id, dim, event.getPos().toImmutable(), banner.getName(), bannerColor(banner), Memory.VALID);
        if (existing >= 0) anchors.set(existing, anchor); else anchors.add(anchor);
        Memory.setAnchors(stack, anchors);
        glowBurst((WorldServer) world, event.getPos());
        if (existing < 0) {
            if (!player.capabilities.isCreativeMode) player.addExperienceLevel(-xp);
            stack.damageItem(1, player);
        }
        say(player, existing >= 0 ? "message.endercompass.updated" : "message.endercompass.registered", anchor.name);
    }

    @SubscribeEvent
    public void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!isCompass(event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (event.getWorld().isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
        int slot = event.getHand() == EnumHand.MAIN_HAND ? player.inventory.currentItem : 40;
        open(player, slot, player.isSneaking());
    }

    @SubscribeEvent
    public void death(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        BlockPos pos = player.getPosition();
        persisted(player).setIntArray(DEATH, new int[]{player.dimension, pos.getX(), pos.getY(), pos.getZ()});
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        if (event.getAmount() > 0 && event.getEntityLiving() instanceof EntityPlayerMP) cancel((EntityPlayerMP) event.getEntityLiving(), true);
    }

    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.player instanceof EntityPlayerMP) cancel((EntityPlayerMP) event.player, false); }
    @SubscribeEvent public void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) { if (event.player instanceof EntityPlayerMP) cancel((EntityPlayerMP) event.player, true); }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        glowHold(player);
        tickChannel(player);
        int[] death = lastDeath(player);
        if (death == null || death[0] != player.dimension || player.getDistanceSq(death[1] + .5, death[2], death[3] + .5) > 9) return;
        boolean tracking = false;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack s = player.inventory.getStackInSlot(i);
            if (isCompass(s) && Memory.trackingDeath(s)) { Memory.setTrackingDeath(s, false); Memory.setDeath(s, null); tracking = true; }
        }
        if (tracking) { clearDeath(player); say(player, "message.endercompass.death_reached"); }
    }

    // ------------------------------------------------------------------ teleport channel

    private static final class Session {
        final UUID stack; final int dim; final double x, y, z; final long finish; final int total; final UUID anchor; final boolean death;
        Session(UUID stack, int dim, double x, double y, double z, long finish, int total, UUID anchor, boolean death) {
            this.stack = stack; this.dim = dim; this.x = x; this.y = y; this.z = z; this.finish = finish; this.total = total; this.anchor = anchor; this.death = death;
        }
    }

    private static final Map<UUID, Session> ACTIVE = new HashMap<>();

    /** Returns the translation key explaining why a teleport can't start, or null when it can. */
    static String blocker(EntityPlayer player, ItemStack stack, int targetDim) {
        boolean cross = targetDim != player.dimension;
        if (Memory.pearls(stack) < 1) return "gui.endercompass.need_pearl";
        if (cross && Memory.chorus(stack) < 8) return "gui.endercompass.need_chorus";
        if (stack.getMaxDamage() - stack.getItemDamage() < (cross ? 4 : 1)) return "message.endercompass.durability_missing";
        if (player.getCooldownTracker().hasCooldown(Items.COMPASS)) return "message.endercompass.cooldown";
        return null;
    }

    static void start(EntityPlayerMP player, ItemStack stack, UUID anchor, boolean death) {
        if (ACTIVE.containsKey(player.getUniqueID()) || player.isRiding()) return;
        int targetDim;
        if (death) {
            int[] d = lastDeath(player);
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
        int total = targetDim != player.dimension ? 100 : 60;
        long finish = player.world.getTotalWorldTime() + total;
        ACTIVE.put(player.getUniqueID(), new Session(Memory.stackId(stack), player.dimension, player.posX, player.posY, player.posZ, finish, total, anchor, death));
        say(player, "message.endercompass.channeling");
    }

    static Memory.Anchor find(ItemStack stack, UUID id) {
        if (id == null) return null;
        for (Memory.Anchor a : Memory.anchors(stack)) if (a.id.equals(id)) return a;
        return null;
    }

    private static ItemStack stackById(EntityPlayerMP player, UUID id) {
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack s = player.inventory.getStackInSlot(i);
            if (isCompass(s) && Memory.has(s) && id.equals(Memory.stackId(s))) return s;
        }
        return ItemStack.EMPTY;
    }

    static void cancel(EntityPlayerMP player, boolean tell) {
        if (ACTIVE.remove(player.getUniqueID()) == null) return;
        if (player.openContainer instanceof CompassContainer) player.closeScreen();
        if (tell) say(player, "message.endercompass.cancelled");
    }

    /** Ticks left in the player's channel, 0 when none. */
    public static int remaining(EntityPlayer player) {
        Session s = ACTIVE.get(player.getUniqueID());
        return s == null ? 0 : (int) Math.max(1, s.finish - player.world.getTotalWorldTime());
    }
    public static int total(EntityPlayer player) { Session s = ACTIVE.get(player.getUniqueID()); return s == null ? 0 : s.total; }

    /** The moment a Banner is saved: enchantment glyphs and sparkles, like an enchanting table. */
    static void glowBurst(WorldServer world, BlockPos pos) {
        world.spawnParticle(net.minecraft.util.EnumParticleTypes.ENCHANTMENT_TABLE, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 70, 0, 0, 0, 1.2);
        world.spawnParticle(net.minecraft.util.EnumParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 16, .4, .4, .4, .02);
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1f, 1.2f);
    }

    /** While a player holds the Compass, its active Banner keeps a faint glow. */
    static void glowHold(EntityPlayerMP player) {
        if (player.ticksExisted % 10 != 0) return;
        for (EnumHand hand : EnumHand.values()) {
            ItemStack stack = player.getHeldItem(hand);
            if (!isCompass(stack) || !Memory.has(stack)) continue;
            Memory.Anchor a = find(stack, Memory.active(stack));
            if (a == null || a.dim != player.dimension) continue;
            BlockPos pos = a.pos;
            if (player.getDistanceSq(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 48 * 48) continue;
            WorldServer world = (WorldServer) player.world;
            world.spawnParticle(net.minecraft.util.EnumParticleTypes.ENCHANTMENT_TABLE, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 4, 0, 0, 0, 1.0);
            if (player.ticksExisted % 40 == 0) world.spawnParticle(net.minecraft.util.EnumParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 1, .35, .35, .35, .01);
            return;
        }
    }

    private static void tickChannel(EntityPlayerMP player) {
        Session s = ACTIVE.get(player.getUniqueID());
        if (s == null) return;
        // The channel runs inside the Compass screen: closing it (Esc) cancels.
        if (!(player.openContainer instanceof CompassContainer) || !s.stack.equals(((CompassContainer) player.openContainer).stackId())) { cancel(player, true); return; }
        ItemStack stack = stackById(player, s.stack);
        if (!player.isEntityAlive() || player.isRiding() || stack.isEmpty() || player.dimension != s.dim
                || player.getDistanceSq(s.x, s.y, s.z) > 4.0) { cancel(player, true); return; }
        long now = player.world.getTotalWorldTime();
        if (now % 10 == 0) player.world.playSound(null, player.getPosition(), SoundEvents.ENTITY_ENDERMEN_AMBIENT, SoundCategory.PLAYERS, .35f, 1.3f);
        if (now >= s.finish) { ACTIVE.remove(player.getUniqueID()); complete(player, stack, s); }
    }

    private static void complete(EntityPlayerMP player, ItemStack stack, Session s) {
        if (player.openContainer instanceof CompassContainer) player.closeScreen();
        int dim; BlockPos target;
        if (s.death) {
            int[] d = lastDeath(player);
            if (d == null) return;
            dim = d[0]; target = new BlockPos(d[1], d[2], d[3]);
        } else {
            Memory.Anchor a = find(stack, s.anchor);
            if (a == null) return;
            WorldServer w = world(player, a.dim);
            TileEntityBanner banner = w == null ? null : namedBanner(w, a.pos);
            if (banner == null || !banner.getName().equals(a.name)) { say(player, "message.endercompass.signal_lost"); return; }
            dim = a.dim; target = a.pos;
        }
        String blocked = blocker(player, stack, dim);
        if (blocked != null) { say(player, blocked, Memory.chorus(stack)); return; }
        WorldServer destination = world(player, dim);
        if (destination == null) { say(player, "message.endercompass.signal_lost"); return; }
        BlockPos safe = safeArrival(destination, target, 4);
        if (safe == null) { say(player, "message.endercompass.unsafe"); return; }
        boolean cross = dim != player.dimension;
        Memory.setFuel(stack, Memory.pearls(stack) - 1, Memory.chorus(stack) - (cross ? 8 : 0));
        stack.damageItem(cross ? 4 : 1, player);
        float yaw = player.rotationYaw, pitch = player.rotationPitch;
        double x = safe.getX() + .5, y = safe.getY(), z = safe.getZ() + .5;
        if (cross) {
            player.changeDimension(dim, new ITeleporter() {
                @Override public void placeEntity(World world, Entity entity, float rotationYaw) { entity.setLocationAndAngles(x, y, z, yaw, pitch); }
            });
        }
        player.connection.setPlayerLocation(x, y, z, yaw, pitch);
        if (s.death) {
            clearDeath(player);
            for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
                ItemStack c = player.inventory.getStackInSlot(i);
                if (isCompass(c) && Memory.has(c)) { Memory.setTrackingDeath(c, false); Memory.setDeath(c, null); }
            }
        }
        player.attackEntityFrom(DamageSource.FALL, 5.0f);
        player.getCooldownTracker().setCooldown(Items.COMPASS, cross ? 600 : 200);
        destination.playSound(null, safe, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1f, 1f);
    }

    static BlockPos safeArrival(World world, BlockPos anchor, int radius) {
        for (int y = 1; y <= 3; y++) for (int r = 0; r <= radius; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockPos feet = anchor.add(x, y - 1, z);
            if (safe(world, feet)) return feet;
        }
        return null;
    }

    private static boolean safe(World world, BlockPos feet) {
        IBlockState floor = world.getBlockState(feet.down()), body = world.getBlockState(feet), head = world.getBlockState(feet.up());
        if (!floor.isSideSolid(world, feet.down(), EnumFacing.UP)) return false;
        if (body.getCollisionBoundingBox(world, feet) != Block.NULL_AABB || head.getCollisionBoundingBox(world, feet.up()) != Block.NULL_AABB) return false;
        Block f = floor.getBlock();
        return f != Blocks.MAGMA && f != Blocks.CACTUS && !body.getMaterial().isLiquid() && body.getBlock() != Blocks.FIRE && !head.getMaterial().isLiquid();
    }

    static List<Memory.Anchor> copy(List<Memory.Anchor> list) { return new ArrayList<>(list); }
}
