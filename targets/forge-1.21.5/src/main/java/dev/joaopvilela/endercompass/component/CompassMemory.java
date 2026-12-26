package dev.joaopvilela.endercompass.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record CompassMemory(int version, UUID stackId, List<AnchorData> anchors,
                            Optional<UUID> activeAnchor, int pearls, int chorus,
                            boolean upgradedRecovery) {
    public static final int FORMAT = 1;
    public static final Codec<CompassMemory> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, FORMAT).fieldOf("version").forGetter(CompassMemory::version),
            Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("stack_id").forGetter(CompassMemory::stackId),
            AnchorData.CODEC.listOf().validate(v -> v.size() <= 64
                    ? com.mojang.serialization.DataResult.success(List.copyOf(v))
                    : com.mojang.serialization.DataResult.error(() -> "too many anchors"))
                    .fieldOf("anchors").forGetter(CompassMemory::anchors),
            Codec.STRING.xmap(UUID::fromString, UUID::toString).optionalFieldOf("active")
                    .forGetter(CompassMemory::activeAnchor),
            Codec.intRange(0, 16).fieldOf("pearls").forGetter(CompassMemory::pearls),
            Codec.intRange(0, 64).fieldOf("chorus").forGetter(CompassMemory::chorus),
            Codec.BOOL.fieldOf("upgraded_recovery").forGetter(CompassMemory::upgradedRecovery)
    ).apply(i, CompassMemory::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CompassMemory> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public CompassMemory {
        anchors = List.copyOf(anchors);
    }
    public static CompassMemory empty(boolean recovery) {
        return new CompassMemory(FORMAT, UUID.randomUUID(), List.of(), Optional.empty(), 0, 0, recovery);
    }
    public CompassMemory withAnchor(AnchorData anchor, int limit) {
        var copy = new java.util.ArrayList<>(anchors);
        int existing = -1;
        for (int i = 0; i < copy.size(); i++) if (copy.get(i).id().equals(anchor.id())) existing = i;
        if (existing >= 0) copy.set(existing, anchor);
        else if (copy.size() < limit) copy.add(anchor);
        return new CompassMemory(version, stackId, copy, activeAnchor, pearls, chorus, upgradedRecovery);
    }
    public CompassMemory select(UUID id) {
        if (anchors.stream().noneMatch(a -> a.id().equals(id))) return this;
        return new CompassMemory(version, stackId, anchors, Optional.of(id), pearls, chorus, upgradedRecovery);
    }
    public CompassMemory remove(UUID id) {
        var copy = anchors.stream().filter(a -> !a.id().equals(id)).toList();
        return new CompassMemory(version, stackId, copy,
                activeAnchor.filter(active -> !active.equals(id)), pearls, chorus, upgradedRecovery);
    }
    public CompassMemory withFuel(int newPearls, int newChorus) {
        return new CompassMemory(version, stackId, anchors, activeAnchor,
                Math.clamp(newPearls, 0, 16), Math.clamp(newChorus, 0, 64), upgradedRecovery);
    }
    public CompassMemory withAnchors(List<AnchorData> updated) {
        return new CompassMemory(version, stackId, updated, activeAnchor, pearls, chorus, upgradedRecovery);
    }
    public CompassMemory withKnownCharges(UUID anchorId, int charges) {
        var updated = anchors.stream().map(a -> a.id().equals(anchorId)
                ? new AnchorData(a.id(), a.type(), a.dimension(), a.pos(), a.name(), a.bannerColor(),
                        a.registeredAt(), a.status(), Math.clamp(charges, 0, 4))
                : a).toList();
        return withAnchors(updated);
    }
    public CompassMemory clearActive() {
        return new CompassMemory(version, stackId, anchors, Optional.empty(), pearls, chorus, upgradedRecovery);
    }
    public CompassMemory move(UUID id, int delta) {
        var copy = new java.util.ArrayList<>(anchors);
        int from = -1;
        for (int i = 0; i < copy.size(); i++) if (copy.get(i).id().equals(id)) { from = i; break; }
        if (from < 0) return this;
        int to = Math.clamp(from + delta, 0, copy.size() - 1);
        if (to == from) return this;
        java.util.Collections.swap(copy, from, to);
        return withAnchors(copy);
    }
}
