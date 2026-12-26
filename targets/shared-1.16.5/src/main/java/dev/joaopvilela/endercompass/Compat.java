package dev.joaopvilela.endercompass;

import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Small bridges to APIs that older Minecraft versions lack. Deaths are tracked by the mod before 1.19. */
public final class Compat extends SavedData {
    public Compat() { super(NAME); }
    @Override public void load(CompoundTag tag) { deaths.putAll(read(tag).deaths); }
    public static MutableComponent tr(String key, Object... args) { return new TranslatableComponent(key, args); }
    public static MutableComponent lit(String text) { return new TextComponent(text); }
    public static ItemStack one(ItemStack stack) { ItemStack copy = stack.copy(); copy.setCount(1); return copy; }

    private static final String NAME = "endercompass_deaths";
    private static final Set<UUID> DYING = new HashSet<>();
    private static Optional<GlobalPos> client = Optional.empty();
    private final Map<UUID, GlobalPos> deaths = new HashMap<>();

    private static Compat data(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(Compat::new, NAME);
    }
    public static Optional<GlobalPos> death(Player player) {
        return player instanceof ServerPlayer server ? Optional.ofNullable(data(server).deaths.get(player.getUUID())) : client;
    }
    public static void setDeath(Player player, Optional<GlobalPos> pos) {
        if (!(player instanceof ServerPlayer server)) { client = pos; return; }
        Compat data = data(server);
        if (pos.isPresent()) data.deaths.put(player.getUUID(), pos.get()); else data.deaths.remove(player.getUUID());
        data.setDirty();
    }
    /** Called every server tick: records where the player died, once per death. */
    public static void watch(ServerPlayer player) {
        if (!player.isDeadOrDying()) { DYING.remove(player.getUUID()); return; }
        if (DYING.add(player.getUUID())) setDeath(player, Optional.of(GlobalPos.of(player.level.dimension(), player.blockPosition())));
    }
    public static void writePos(FriendlyByteBuf buf, GlobalPos pos) { buf.writeResourceLocation(pos.dimension().location()); buf.writeBlockPos(pos.pos()); }
    public static GlobalPos readPos(FriendlyByteBuf buf) { return GlobalPos.of(ResourceKey.create(net.minecraft.core.Registry.DIMENSION_REGISTRY, buf.readResourceLocation()), buf.readBlockPos()); }

    private static Compat read(CompoundTag tag) {
        Compat data = new Compat();
        for (Tag value : tag.getList("deaths", Tag.TAG_COMPOUND)) {
            CompoundTag row = (CompoundTag) value;
            data.deaths.put(row.getUUID("id"), GlobalPos.of(ResourceKey.create(net.minecraft.core.Registry.DIMENSION_REGISTRY, new ResourceLocation(row.getString("dim"))),
                    net.minecraft.core.BlockPos.of(row.getLong("pos"))));
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        deaths.forEach((id, pos) -> { CompoundTag row = new CompoundTag(); row.putUUID("id", id);
            row.putString("dim", pos.dimension().location().toString()); row.putLong("pos", pos.pos().asLong()); list.add(row); });
        tag.put("deaths", list); return tag;
    }
}
