package dev.joaopvilela.endercompass.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import java.util.UUID;

public record AnchorData(UUID id, Type type, ResourceLocation dimension, BlockPos pos,
                         String name, int bannerColor, long registeredAt, Status status, int knownCharges) {
    public static final Codec<AnchorData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("id").forGetter(AnchorData::id),
            Type.CODEC.fieldOf("type").forGetter(AnchorData::type),
            ResourceLocation.CODEC.fieldOf("dimension").forGetter(AnchorData::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(AnchorData::pos),
            Codec.STRING.flatXmap(s -> s.length() <= 128 ? com.mojang.serialization.DataResult.success(s)
                    : com.mojang.serialization.DataResult.error("anchor name too long"), com.mojang.serialization.DataResult::success)
                    .fieldOf("name").forGetter(AnchorData::name),
            Codec.INT.fieldOf("banner_color").forGetter(AnchorData::bannerColor),
            Codec.LONG.fieldOf("registered_at").forGetter(AnchorData::registeredAt),
            Status.CODEC.fieldOf("status").forGetter(AnchorData::status),
            Codec.intRange(-1, 4).optionalFieldOf("known_charges", -1).forGetter(AnchorData::knownCharges)
    ).apply(i, AnchorData::new));

    public enum Type implements StringRepresentable { LODESTONE, RESPAWN_ANCHOR;
        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values, n -> java.util.Arrays.stream(Type.values()).filter(e -> e.getSerializedName().equals(n)).findFirst().orElse(null));
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public enum Status implements StringRepresentable { VALID, NO_SIGNAL, UNLOADED, DIMENSION_UNAVAILABLE;
        public static final Codec<Status> CODEC = StringRepresentable.fromEnum(Status::values, n -> java.util.Arrays.stream(Status.values()).filter(e -> e.getSerializedName().equals(n)).findFirst().orElse(null));
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
}
