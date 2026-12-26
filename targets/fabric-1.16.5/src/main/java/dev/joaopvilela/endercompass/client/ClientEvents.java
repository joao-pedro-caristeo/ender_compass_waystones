package dev.joaopvilela.endercompass.client;
import dev.joaopvilela.endercompass.CompassService;
import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.network.ModPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.gui.screens.MenuScreens;
public final class ClientEvents implements ClientModInitializer {
    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(ModMenus.COMPASS.get(), CompassScreen::new);
        ItemTooltipCallback.EVENT.register((stack, flag, lines) -> CompassService.tooltip(stack, lines));
        ModPayloads.registerClient();
    }
}
