package dev.joaopvilela.endercompass.network;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import java.util.Optional;
public final class ModPayloads {
    private static final ResourceLocation CLEAR = new ResourceLocation("endercompass", "clear_death_location");
    public static void clearDeath(ServerPlayer player) { ServerPlayNetworking.send(player, CLEAR, PacketByteBufs.empty()); }
    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(CLEAR, (client, handler, buffer, sender) -> client.execute(() -> {
            if (client.player != null) dev.joaopvilela.endercompass.Compat.setDeath(client.player, Optional.empty());
        }));
    }
}
