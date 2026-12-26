package dev.joaopvilela.endercompass;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Compass memory kept in the stack's NBT. Below 1.16 every destination is a named Banner. */
public final class Memory {
    public static final String ROOT = "endercompass";
    public static final int MAX_PEARLS = 16, MAX_CHORUS = 64, MAX_ANCHORS = 8;
    public static final int VALID = 0, NO_SIGNAL = 1, DIMENSION_UNAVAILABLE = 2;

    public static final class Anchor {
        public final UUID id; public final int dim; public final BlockPos pos; public final String name; public final int color;
        public int status;
        public Anchor(UUID id, int dim, BlockPos pos, String name, int color, int status) {
            this.id = id; this.dim = dim; this.pos = pos; this.name = name; this.color = color; this.status = status;
        }
        CompoundTag write() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id.toString()); t.putInt("dim", dim); t.putLong("pos", pos.asLong());
            t.putString("name", name); t.putInt("color", color); t.putInt("status", status);
            return t;
        }
        static Anchor read(CompoundTag t) {
            return new Anchor(UUID.fromString(t.getString("id")), t.getInt("dim"), BlockPos.of(t.getLong("pos")),
                    t.getString("name"), t.getInt("color"), t.getInt("status"));
        }
    }

    public static UUID anchorId(int dim, BlockPos pos) {
        return UUID.nameUUIDFromBytes(("endercompass:" + dim + ":" + pos.asLong()).getBytes(StandardCharsets.UTF_8));
    }

    public static CompoundTag root(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(ROOT, 10)) {
            CompoundTag r = new CompoundTag();
            r.putString("stack", UUID.randomUUID().toString());
            r.put("anchors", new ListTag());
            tag.put(ROOT, r);
        }
        return tag.getCompound(ROOT);
    }

    public static boolean has(ItemStack stack) { return stack.hasTag() && stack.getTag().contains(ROOT, 10); }
    public static UUID stackId(ItemStack stack) { return UUID.fromString(root(stack).getString("stack")); }

    public static List<Anchor> anchors(ItemStack stack) {
        List<Anchor> list = new ArrayList<>();
        if (!has(stack)) return list;
        ListTag l = root(stack).getList("anchors", 10);
        for (int i = 0; i < l.size(); i++) list.add(Anchor.read(l.getCompound(i)));
        return list;
    }

    public static void setAnchors(ItemStack stack, List<Anchor> anchors) {
        ListTag l = new ListTag();
        for (Anchor a : anchors) l.add(a.write());
        root(stack).put("anchors", l);
    }

    public static UUID active(ItemStack stack) {
        if (!has(stack)) return null;
        CompoundTag r = root(stack);
        return r.contains("active", 8) ? UUID.fromString(r.getString("active")) : null;
    }

    public static void setActive(ItemStack stack, UUID id) {
        CompoundTag r = root(stack);
        r.remove("active");
        if (id != null) r.putString("active", id.toString());
        r.remove("trackDeath");
    }

    public static boolean trackingDeath(ItemStack stack) { return has(stack) && root(stack).getBoolean("trackDeath"); }

    public static void setTrackingDeath(ItemStack stack, boolean on) {
        CompoundTag r = root(stack);
        if (on) { r.remove("active"); r.putBoolean("trackDeath", true); } else r.remove("trackDeath");
    }

    public static int pearls(ItemStack stack) { return has(stack) ? root(stack).getInt("pearls") : 0; }
    public static int chorus(ItemStack stack) { return has(stack) ? root(stack).getInt("chorus") : 0; }

    public static void setFuel(ItemStack stack, int pearls, int chorus) {
        CompoundTag r = root(stack);
        r.putInt("pearls", Math.max(0, Math.min(MAX_PEARLS, pearls)));
        r.putInt("chorus", Math.max(0, Math.min(MAX_CHORUS, chorus)));
    }

    /** Copy of the player's last death, written by the server when the menu opens so the client can show it. */
    public static int[] death(ItemStack stack) {
        if (!has(stack) || !root(stack).contains("death", 11)) return null;
        return root(stack).getIntArray("death");
    }

    public static void setDeath(ItemStack stack, int[] death) {
        if (death == null) root(stack).remove("death"); else root(stack).put("death", new IntArrayTag(death));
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
