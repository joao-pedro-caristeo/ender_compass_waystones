package dev.joaopvilela.endercompass.network;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.NetworkDirection;
import net.neoforged.neoforge.network.NetworkRegistry;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.simple.SimpleChannel;
import java.util.Optional;

public final class ModPayloads {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("endercompass", "network"), () -> "1", "1"::equals, "1"::equals);
    private record ClearDeath() {}
    public static void register() {
        CHANNEL.registerMessage(0, ClearDeath.class, (packet, buf) -> {}, buf -> new ClearDeath(), (packet, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(ClientHandler::clear);
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    public static void clearDeath(ServerPlayer player) { CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClearDeath()); }
    private static final class ClientHandler {
        private static void clear() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null) player.setLastDeathLocation(Optional.empty());
        }
    }
}
