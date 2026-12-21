package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

public final class ClientEvents {
    public static void register(FMLJavaModLoadingContext context) {
        DeferredRegister<MenuScreens.ScreenConstructor<?, ?>> screens =
                DeferredRegister.create(ClientRegistries.MENU_SCREEN, EnderCompass.MOD_ID);
        screens.register("compass", () -> (MenuScreens.ScreenConstructor<CompassMenu, CompassScreen>) CompassScreen::new);
        screens.register(context.getModBusGroup());
    }

    public static void clearDeath() {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
    }
}
