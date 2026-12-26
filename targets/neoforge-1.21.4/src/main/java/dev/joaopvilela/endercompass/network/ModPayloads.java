package dev.joaopvilela.endercompass.network;

import dev.joaopvilela.endercompass.EnderCompass;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = EnderCompass.MOD_ID)
public final class ModPayloads {
    private ModPayloads() {}
    public static void sendClearDeath(net.minecraft.server.level.ServerPlayer player) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new ClearDeathLocationPayload());
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(ClearDeathLocationPayload.TYPE, ClearDeathLocationPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    var player = net.minecraft.client.Minecraft.getInstance().player;
                    if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
                }));
    }
}
