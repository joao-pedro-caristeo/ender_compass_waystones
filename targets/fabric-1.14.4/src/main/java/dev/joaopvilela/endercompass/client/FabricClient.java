package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.CompassMenu;
import dev.joaopvilela.endercompass.Core;
import dev.joaopvilela.endercompass.EnderCompass;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.screen.ScreenProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TranslatableComponent;

public final class FabricClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ScreenProviderRegistry.INSTANCE.<CompassMenu>registerFactory(EnderCompass.MENU,
                menu -> new CompassScreen(menu, Minecraft.getInstance().player.inventory, new TranslatableComponent("gui.endercompass.title")));
        ItemTooltipCallback.EVENT.register((stack, flag, lines) -> Core.tooltip(stack, lines));
        Needle.install();
    }
}
