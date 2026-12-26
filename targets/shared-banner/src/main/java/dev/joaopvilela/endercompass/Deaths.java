package dev.joaopvilela.endercompass;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Last death per player ({dim, x, y, z}), tracked by the mod itself: there is no Recovery Compass below 1.19. */
public final class Deaths extends SavedData {
    private static final String NAME = "endercompass_deaths";
    private static final Set<UUID> DYING = new HashSet<>();
    private final Map<UUID, int[]> deaths = new HashMap<>();

    public Deaths() { super(NAME); }

    private static Deaths data(ServerPlayer player) {
        return player.getServer().getLevel(DimensionType.OVERWORLD).getDataStorage().computeIfAbsent(Deaths::new, NAME);
    }
    public static int[] get(ServerPlayer player) { return data(player).deaths.get(player.getUUID()); }
    public static void clear(ServerPlayer player) { Deaths d = data(player); if (d.deaths.remove(player.getUUID()) != null) d.setDirty(); }

    /** Called every server tick: records where the player died, once per death. */
    public static void watch(ServerPlayer player) {
        if (player.isAlive()) { DYING.remove(player.getUUID()); return; }
        if (!DYING.add(player.getUUID())) return;
        Deaths d = data(player);
        d.deaths.put(player.getUUID(), new int[]{player.dimension.getId(), (int) Math.floor(Core.x(player)), (int) Math.floor(Core.y(player)), (int) Math.floor(Core.z(player))});
        d.setDirty();
    }

    @Override public void load(CompoundTag tag) {
        for (String key : tag.getAllKeys()) deaths.put(UUID.fromString(key), tag.getIntArray(key));
    }
    @Override public CompoundTag save(CompoundTag tag) {
        for (Map.Entry<UUID, int[]> e : deaths.entrySet()) tag.putIntArray(e.getKey().toString(), e.getValue());
        return tag;
    }
}
