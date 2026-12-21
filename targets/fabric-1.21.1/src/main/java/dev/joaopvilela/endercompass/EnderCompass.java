package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.registry.ModComponents;
import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.network.ModPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;

public final class EnderCompass implements ModInitializer {
    public static final String MOD_ID = "endercompass";

    @Override public void onInitialize() {
        ModComponents.register();
        ModMenus.register();
        ModPayloads.register();
        DefaultItemComponentEvents.MODIFY.register(context -> {
            context.modify(Items.COMPASS, builder -> builder
                    .set(DataComponents.MAX_STACK_SIZE, 1)
                    .set(DataComponents.MAX_DAMAGE, ServerConfig.DEFAULT_COMPASS_DURABILITY)
                    .set(DataComponents.DAMAGE, 0));
            context.modify(Items.RECOVERY_COMPASS, builder -> builder.set(DataComponents.MAX_STACK_SIZE, 1));
        });
        ServerLifecycleEvents.SERVER_STARTING.register(ServerConfig::load);
        CompassEvents.register();
    }
}
