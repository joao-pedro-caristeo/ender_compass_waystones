package dev.joaopvilela.endercompass.common;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Compass memory kept in the stack's NBT. Below 1.16 every destination is a named Banner. */
public final class Memory {
    public static final String ROOT = "endercompass";
    public static final int MAX_PEARLS = 16, MAX_CHORUS = 64;
    public static final int VALID = 0, NO_SIGNAL = 1, DIMENSION_UNAVAILABLE = 2;

    public static final class Anchor {
        public final UUID id; public final int dim; public final BlockPos pos; public final String name; public final int color;
        public int status;
        public Anchor(UUID id, int dim, BlockPos pos, String name, int color, int status) {
            this.id = id; this.dim = dim; this.pos = pos; this.name = name; this.color = color; this.status = status;
        }
        NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setUniqueId("id", id); t.setInteger("dim", dim); t.setLong("pos", pos.toLong());
            t.setString("name", name); t.setInteger("color", color); t.setInteger("status", status);
            return t;
        }
        static Anchor read(NBTTagCompound t) {
            return new Anchor(t.getUniqueId("id"), t.getInteger("dim"), BlockPos.fromLong(t.getLong("pos")),
                    t.getString("name"), t.getInteger("color"), t.getInteger("status"));
        }
    }

    public static UUID anchorId(int dim, BlockPos pos) {
        return UUID.nameUUIDFromBytes(("endercompass:" + dim + ":" + pos.toLong()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static NBTTagCompound root(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) { tag = new NBTTagCompound(); stack.setTagCompound(tag); }
        if (!tag.hasKey(ROOT, 10)) {
            NBTTagCompound r = new NBTTagCompound();
            r.setUniqueId("stack", UUID.randomUUID());
            r.setTag("anchors", new NBTTagList());
            tag.setTag(ROOT, r);
        }
        return tag.getCompoundTag(ROOT);
    }

    public static boolean has(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(ROOT, 10);
    }

    public static UUID stackId(ItemStack stack) { return root(stack).getUniqueId("stack"); }

    public static List<Anchor> anchors(ItemStack stack) {
        List<Anchor> list = new ArrayList<>();
        if (!has(stack)) return list;
        NBTTagList l = root(stack).getTagList("anchors", 10);
        for (int i = 0; i < l.tagCount(); i++) list.add(Anchor.read(l.getCompoundTagAt(i)));
        return list;
    }

    public static void setAnchors(ItemStack stack, List<Anchor> anchors) {
        NBTTagList l = new NBTTagList();
        for (Anchor a : anchors) l.appendTag(a.write());
        root(stack).setTag("anchors", l);
    }

    public static UUID active(ItemStack stack) {
        if (!has(stack)) return null;
        NBTTagCompound r = root(stack);
        return r.hasUniqueId("active") ? r.getUniqueId("active") : null;
    }

    public static void setActive(ItemStack stack, UUID id) {
        NBTTagCompound r = root(stack);
        r.removeTag("activeMost"); r.removeTag("activeLeast");
        if (id != null) r.setUniqueId("active", id);
        r.removeTag("trackDeath");
    }

    public static boolean trackingDeath(ItemStack stack) { return has(stack) && root(stack).getBoolean("trackDeath"); }

    public static void setTrackingDeath(ItemStack stack, boolean on) {
        NBTTagCompound r = root(stack);
        if (on) { r.removeTag("activeMost"); r.removeTag("activeLeast"); r.setBoolean("trackDeath", true); }
        else r.removeTag("trackDeath");
    }

    public static int pearls(ItemStack stack) { return has(stack) ? root(stack).getInteger("pearls") : 0; }
    public static int chorus(ItemStack stack) { return has(stack) ? root(stack).getInteger("chorus") : 0; }

    public static void setFuel(ItemStack stack, int pearls, int chorus) {
        NBTTagCompound r = root(stack);
        r.setInteger("pearls", Math.max(0, Math.min(MAX_PEARLS, pearls)));
        r.setInteger("chorus", Math.max(0, Math.min(MAX_CHORUS, chorus)));
    }

    /** Copy of the player's last death, written by the server when the menu opens so the client can show it. */
    public static int[] death(ItemStack stack) {
        if (!has(stack) || !root(stack).hasKey("death", 11)) return null;
        return root(stack).getIntArray("death");
    }

    public static void setDeath(ItemStack stack, int[] death) {
        if (death == null) root(stack).removeTag("death"); else root(stack).setTag("death", new net.minecraft.nbt.NBTTagIntArray(death));
    }

    /** Target the needle points at: {dim, x, y, z}, or null. */
    public static int[] target(ItemStack stack) {
        if (trackingDeath(stack)) return death(stack);
        UUID active = active(stack);
        if (active == null) return null;
        for (Anchor a : anchors(stack)) if (a.id.equals(active)) return new int[]{a.dim, a.pos.getX(), a.pos.getY(), a.pos.getZ()};
        return null;
    }

    private Memory() {}
}
