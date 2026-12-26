package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.network.ClearDeathLocationPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;

public final class ClientEvents implements ClientModInitializer {
    @Override public void onInitializeClient() {
        MenuScreens.register(ModMenus.COMPASS.get(), CompassScreen::new);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> dev.joaopvilela.endercompass.CompassEvents.tooltip(stack, lines));
        ClientPlayNetworking.registerGlobalReceiver(ClearDeathLocationPayload.TYPE, (payload, context) -> {
            var player = context.client().player;
            if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
        });
    }
}
