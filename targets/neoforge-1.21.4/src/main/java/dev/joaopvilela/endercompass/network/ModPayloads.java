package dev.joaopvilela.endercompass.network;

import dev.joaopvilela.endercompass.EnderCompass;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = EnderCompass.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModPayloads {
    private ModPayloads() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(ClearDeathLocationPayload.TYPE, ClearDeathLocationPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
                }));
    }
}
