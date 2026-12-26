package dev.joaopvilela.endercompass.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.Optional;

public final class ModPayloads {
    private record ClearDeath() {}
    private static final SimpleChannel CHANNEL =
            ChannelBuilder.named(new ResourceLocation("endercompass", "main")).networkProtocolVersion(1).simpleChannel();

    public static void register() {
        CHANNEL.messageBuilder(ClearDeath.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buf) -> {})
                .decoder(buf -> new ClearDeath())
                .consumerMainThread((message, context) -> ClientHandler.clear()).add();
    }
    public static void clearDeath(ServerPlayer player) { CHANNEL.send(new ClearDeath(), PacketDistributor.PLAYER.with(player)); }
    private static final class ClientHandler {
        private static void clear() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null) player.setLastDeathLocation(Optional.empty());
        }
    }
    private ModPayloads() {}
}
