package dev.joaopvilela.endercompass.client;
import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import dev.joaopvilela.endercompass.network.ClearDeathLocationPayload;
@EventBusSubscriber(modid = EnderCompass.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent public static void screens(RegisterEvent event) {
        event.register(ClientRegistries.MENU_SCREEN, Identifier.fromNamespaceAndPath(EnderCompass.MOD_ID, "compass"),
                () -> (MenuScreens.ScreenConstructor<CompassMenu, CompassScreen>) CompassScreen::new);
    }
    @SubscribeEvent public static void payloads(RegisterClientPayloadHandlersEvent event) {
        event.register(ClearDeathLocationPayload.TYPE, (payload, context) -> context.enqueueWork(() -> {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
        }));
    }
}
