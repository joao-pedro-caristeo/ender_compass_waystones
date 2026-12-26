package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = EnderCompass.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientEvents {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) { event.register(ModMenus.COMPASS.get(), CompassScreen::new); }
}
