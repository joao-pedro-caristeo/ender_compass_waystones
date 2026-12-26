package dev.joaopvilela.endercompass.registry;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import java.util.function.Supplier;
public final class ModMenus {
    private static final MenuType<CompassMenu> TYPE = ScreenHandlerRegistry.registerExtended(new ResourceLocation("endercompass", "compass"), CompassMenu::new);
    public static final Supplier<MenuType<CompassMenu>> COMPASS = () -> TYPE;
    public static void init() {}
}
