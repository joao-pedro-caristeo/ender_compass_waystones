package dev.joaopvilela.endercompass.network;

import dev.joaopvilela.endercompass.EnderCompass;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Tells the client that its own player's last-death location was cleared server-side. */
public record ClearDeathLocationPayload() implements CustomPacketPayload {
    public static final Type<ClearDeathLocationPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(EnderCompass.MOD_ID, "clear_death_location"));
    public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, ClearDeathLocationPayload> CODEC =
            StreamCodec.unit(new ClearDeathLocationPayload());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
