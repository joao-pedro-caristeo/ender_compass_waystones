package dev.joaopvilela.endercompass.anchor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.util.datafix.DataFixTypes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-dimension physical identity. Removing a block discards its UUID permanently. */
public final class AnchorSavedData extends SavedData {
    private record Entry(long pos, UUID id) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                UUIDUtil.CODEC.fieldOf("id").forGetter(Entry::id)).apply(i, Entry::new));
    }
    private static final Codec<AnchorSavedData> CODEC = Entry.CODEC.listOf().fieldOf("anchors").codec()
            .xmap(AnchorSavedData::new, data -> data.identities.entrySet().stream()
                    .map(e -> new Entry(e.getKey().asLong(), e.getValue())).toList());
    private static final SavedDataType<AnchorSavedData> TYPE = new SavedDataType<>(
            Identifier.withDefaultNamespace("endercompass_anchors"), AnchorSavedData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private final Map<BlockPos, UUID> identities = new HashMap<>();
    private AnchorSavedData() {}
    private AnchorSavedData(List<Entry> entries) {
        for (Entry entry : entries) identities.put(BlockPos.of(entry.pos()), entry.id());
    }
    public static AnchorSavedData get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    public UUID identity(BlockPos pos) {
        return identities.computeIfAbsent(pos.immutable(), ignored -> { setDirty(); return UUID.randomUUID(); });
    }
    public boolean matches(BlockPos pos, UUID id) { return id.equals(identities.get(pos)); }
    public void remove(BlockPos pos) { if (identities.remove(pos) != null) setDirty(); }
}
