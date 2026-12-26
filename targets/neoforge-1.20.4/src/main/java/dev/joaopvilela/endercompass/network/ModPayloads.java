package dev.joaopvilela.endercompass.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

import java.util.Optional;

public final class ModPayloads {
    public record ClearDeath() implements CustomPacketPayload {
        public static final ResourceLocation ID = new ResourceLocation("endercompass", "clear_death");
        @Override public void write(FriendlyByteBuf buf) {}
        @Override public ResourceLocation id() { return ID; }
    }
    public static void register() { FMLJavaModLoadingContext.get().getModEventBus().addListener(ModPayloads::onRegister); }
    private static void onRegister(RegisterPayloadHandlerEvent event) {
        event.registrar("endercompass").play(ClearDeath.ID, buf -> new ClearDeath(),
                handler -> handler.client((payload, context) -> context.workHandler().execute(ClientHandler::clear)));
    }
    public static void clearDeath(ServerPlayer player) { PacketDistributor.PLAYER.with(player).send(new ClearDeath()); }
    private static final class ClientHandler {
        private static void clear() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null) player.setLastDeathLocation(Optional.empty());
        }
    }
    private ModPayloads() {}
}
