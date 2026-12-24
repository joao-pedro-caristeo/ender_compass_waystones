package dev.joaopvilela.endercompass.network;

import dev.joaopvilela.endercompass.client.ClientEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** Server-authoritative notification when the last-death destination has been cleared. */
public final class ModPayloads {
    private static final SimpleChannel CHANNEL =
            ChannelBuilder.named("endercompass:main").networkProtocolVersion(1).simpleChannel();

    public static void register() {
        CHANNEL.messageBuilder(ClearDeathLocationPayload.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buf) -> {})
                .decoder(buf -> new ClearDeathLocationPayload())
                .consumerMainThread((message, context) -> ClientEvents.clearDeath()).add();
        CHANNEL.build();
    }

    public static void clearDeath(ServerPlayer player) {
        CHANNEL.send(new ClearDeathLocationPayload(), PacketDistributor.PLAYER.with(player));
    }
    private ModPayloads() {}
}
