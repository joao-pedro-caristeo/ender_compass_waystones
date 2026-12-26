package dev.joaopvilela.endercompass.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-dimension physical identity. Removing a block discards its UUID permanently. */
public final class AnchorSavedData extends SavedData {
    private static final String NAME = "endercompass_anchors";
    private final Map<BlockPos, UUID> identities = new HashMap<>();
    public static AnchorSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(AnchorSavedData::new, AnchorSavedData::load, null), NAME);
    }
    public UUID identity(BlockPos pos) {
        return identities.computeIfAbsent(pos.immutable(), ignored -> { setDirty(); return UUID.randomUUID(); });
    }
    public boolean matches(BlockPos pos, UUID id) { return id.equals(identities.get(pos)); }
    public void remove(BlockPos pos) { if (identities.remove(pos) != null) setDirty(); }
    private static AnchorSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        AnchorSavedData data = new AnchorSavedData();
        ListTag list = tag.getList("anchors", Tag.TAG_COMPOUND);
        for (Tag value : list) {
            CompoundTag row = (CompoundTag) value;
            data.identities.put(BlockPos.of(row.getLong("pos")), row.getUUID("id"));
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        identities.forEach((pos, id) -> { var row = new CompoundTag(); row.putLong("pos", pos.asLong()); row.putUUID("id", id); list.add(row); });
        tag.put("anchors", list); return tag;
    }
}
