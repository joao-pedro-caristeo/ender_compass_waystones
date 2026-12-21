package dev.joaopvilela.endercompass.network;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
public final class ModPayloads {
    public static void register() { PayloadTypeRegistry.clientboundPlay().register(ClearDeathLocationPayload.TYPE, ClearDeathLocationPayload.CODEC); }
    public static void sendClearDeath(ServerPlayer player) { ServerPlayNetworking.send(player, new ClearDeathLocationPayload()); }
    private ModPayloads() {}
}
