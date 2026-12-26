package dev.joaopvilela.endercompass.registry;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import java.util.function.Supplier;

public final class ModMenus {
    private static final MenuType<CompassMenu> TYPE = new ExtendedScreenHandlerType<>(CompassMenu::new, CompassMenu.Opening.CODEC);
    public static final Supplier<MenuType<CompassMenu>> COMPASS = () -> TYPE;
    public static void register() {
        Registry.register(BuiltInRegistries.MENU, ResourceLocation.fromNamespaceAndPath(EnderCompass.MOD_ID, "compass"), TYPE);
    }
    private ModMenus() {}
}
