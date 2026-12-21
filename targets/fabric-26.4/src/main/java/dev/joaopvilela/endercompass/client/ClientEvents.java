package dev.joaopvilela.endercompass.client;
import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.CompassEvents;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import dev.joaopvilela.endercompass.network.ClearDeathLocationPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
public final class ClientEvents implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, Identifier.fromNamespaceAndPath(EnderCompass.MOD_ID, "compass"),
                (MenuScreens.ScreenConstructor<CompassMenu, CompassScreen>) CompassScreen::new);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> CompassEvents.tooltip(stack, lines));
        ClientPlayNetworking.registerGlobalReceiver(ClearDeathLocationPayload.TYPE, (payload, context) -> {
            var player = context.player();
            if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
        });
    }
}
