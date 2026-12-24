package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.registry.ModComponents;
import dev.joaopvilela.endercompass.registry.ModMenus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

@Mod(EnderCompass.MOD_ID)
public final class EnderCompass {
    public static final String MOD_ID = "endercompass";

    public EnderCompass(IEventBus modBus, ModContainer container) {
        ModComponents.REGISTER.register(modBus);
        ModMenus.REGISTER.register(modBus);
        modBus.addListener(EnderCompass::modifyVanillaCompasses);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        NeoForge.EVENT_BUS.register(new CompassEvents());
    }

    private static void modifyVanillaCompasses(ModifyDefaultComponentsEvent event) {
        event.modify(Items.COMPASS, (patch, registries, item) -> patch
                .set(DataComponents.MAX_STACK_SIZE, 1)
                .set(DataComponents.MAX_DAMAGE, ServerConfig.DEFAULT_COMPASS_DURABILITY)
                .set(DataComponents.DAMAGE, 0));
        event.modify(Items.RECOVERY_COMPASS, (patch, registries, item) -> patch
                .set(DataComponents.MAX_STACK_SIZE, 1));
    }
}
