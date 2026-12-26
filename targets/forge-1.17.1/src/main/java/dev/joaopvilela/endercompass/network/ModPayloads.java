package dev.joaopvilela.endercompass.network;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fmllegacy.network.NetworkDirection;
import net.minecraftforge.fmllegacy.network.NetworkRegistry;
import net.minecraftforge.fmllegacy.network.PacketDistributor;
import net.minecraftforge.fmllegacy.network.simple.SimpleChannel;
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
            if (player != null) dev.joaopvilela.endercompass.Compat.setDeath(player, Optional.empty());
        }
    }
}
