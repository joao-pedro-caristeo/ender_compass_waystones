package dev.joaopvilela.endercompass.client;

import net.minecraft.client.gui.screens.MenuScreens;
import dev.joaopvilela.endercompass.registry.ModMenus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ClientEvents {
    public static void register(FMLJavaModLoadingContext context) {
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event ->
                event.enqueueWork(() -> MenuScreens.register(ModMenus.COMPASS.get(), CompassScreen::new)));
    }

    public static void clearDeath() {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) player.setLastDeathLocation(java.util.Optional.empty());
    }
}
