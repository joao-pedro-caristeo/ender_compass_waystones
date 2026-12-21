package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.client.ClientEvents;
import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.network.ModPayloads;
import dev.joaopvilela.endercompass.registry.ModComponents;
import dev.joaopvilela.endercompass.registry.ModMenus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.GatherComponentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(EnderCompass.MOD_ID)
public final class EnderCompass {
    public static final String MOD_ID = "endercompass";

    public EnderCompass(FMLJavaModLoadingContext context) {
        ModComponents.REGISTER.register(context.getModBusGroup());
        ModMenus.REGISTER.register(context.getModBusGroup());
        registerCompassDefaults();
        GatherComponentsEvent.Item.BUS.addListener(EnderCompass::modifyVanillaCompasses);
        context.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        CompassEvents.register();
        ModPayloads.register();
        if (FMLEnvironment.dist == Dist.CLIENT) ClientEvents.register(context);
    }

    private static void registerCompassDefaults() {
        // ItemStacks derive their prototypes from the holder components in 26.4.
        // Append to the vanilla initializer so the defaults survive registry reloads.
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(
                ResourceKey.create(Registries.ITEM, Identifier.withDefaultNamespace("compass")),
                (builder, registries, key) -> builder
                        .set(DataComponents.MAX_STACK_SIZE, 1)
                        .set(DataComponents.MAX_DAMAGE, ServerConfig.DEFAULT_COMPASS_DURABILITY)
                        .set(DataComponents.DAMAGE, 0));
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(
                ResourceKey.create(Registries.ITEM, Identifier.withDefaultNamespace("recovery_compass")),
                (builder, registries, key) -> builder.set(DataComponents.MAX_STACK_SIZE, 1));
    }

    private static void modifyVanillaCompasses(GatherComponentsEvent.Item event) {
        // This hook may run during bootstrap, before the static Items fields are assigned.
        String id = event.getOwner().getDescriptionId();
        if (id.equals("item.minecraft.compass")) {
            event.register(DataComponents.MAX_STACK_SIZE, 1);
            event.register(DataComponents.MAX_DAMAGE, ServerConfig.DEFAULT_COMPASS_DURABILITY);
            event.register(DataComponents.DAMAGE, 0);
        } else if (id.equals("item.minecraft.recovery_compass")) {
            event.register(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
}
