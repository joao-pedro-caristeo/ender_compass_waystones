package dev.joaopvilela.endercompass.registry;

import dev.joaopvilela.endercompass.component.CompassMemory;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;

/** The 1.20.1 vanilla ItemStack NBT equivalent of the persistent data components. */
public final class ModComponents {
    private static final String MEMORY = "EnderCompassMemory";
    private static final String ECHO = "EnderCompassEcho";
    private ModComponents() {}

    public static CompassMemory memory(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(MEMORY, Tag.TAG_COMPOUND)) return null;
        if (!stack.is(Items.COMPASS) && !stack.is(Items.RECOVERY_COMPASS)) return null;
        try {
            return CompassMemory.CODEC.parse(NbtOps.INSTANCE, tag.getCompound(MEMORY)).result().orElse(null);
        } catch (RuntimeException invalidTag) {
            return null;
        }
    }

    public static void setMemory(ItemStack stack, CompassMemory memory) {
        CompassMemory.CODEC.encodeStart(NbtOps.INSTANCE, memory).result()
                .ifPresent(encoded -> stack.getOrCreateTag().put(MEMORY, encoded));
    }

    public static ItemStack echo(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        ItemStack item = tag != null && tag.contains(ECHO, Tag.TAG_COMPOUND) ? ItemStack.of(tag.getCompound(ECHO)) : ItemStack.EMPTY;
        return item.is(Items.RECOVERY_COMPASS) ? dev.joaopvilela.endercompass.Compat.one(item) : ItemStack.EMPTY;
    }

    public static void setEcho(ItemStack stack, ItemStack echo) {
        if (!echo.is(Items.RECOVERY_COMPASS)) {
            if (stack.hasTag()) stack.getTag().remove(ECHO);
        } else {
            stack.getOrCreateTag().put(ECHO, dev.joaopvilela.endercompass.Compat.one(echo).save(new CompoundTag()));
        }
    }

    /** Preserve vanilla compass needle behavior through the standard lodestone NBT tags. */
    public static Optional<GlobalPos> target(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("LodestonePos", Tag.TAG_COMPOUND) || !tag.contains("LodestoneDimension", Tag.TAG_STRING))
            return Optional.empty();
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("LodestoneDimension"));
        return dimension == null ? Optional.empty() : Optional.of(GlobalPos.of(
                ResourceKey.create(Registries.DIMENSION, dimension),
                NbtUtils.readBlockPos(tag.getCompound("LodestonePos"))));
    }

    public static void track(ItemStack stack, GlobalPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.put("LodestonePos", NbtUtils.writeBlockPos(pos.pos()));
        tag.putString("LodestoneDimension", pos.dimension().location().toString());
        tag.putBoolean("LodestoneTracked", false);
    }

    public static void clearTracker(ItemStack stack) {
        if (!stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        tag.remove("LodestonePos");
        tag.remove("LodestoneDimension");
        tag.remove("LodestoneTracked");
    }
}
