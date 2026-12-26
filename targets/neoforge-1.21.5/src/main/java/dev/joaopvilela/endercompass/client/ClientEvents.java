package dev.joaopvilela.endercompass.client;
import dev.joaopvilela.endercompass.EnderCompass;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.network.ClearDeathLocationPayload;
@EventBusSubscriber(modid = EnderCompass.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.COMPASS.get(), CompassScreen::new);
    }
}
