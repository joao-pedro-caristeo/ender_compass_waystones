package dev.joaopvilela.endercompass.registry;
import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.menu.CompassMenu;
import net.minecraft.core.Registry;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.fmllegacy.RegistryObject;
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> REGISTER = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.CONTAINERS, EnderCompass.MOD_ID);
    public static final RegistryObject<MenuType<CompassMenu>> COMPASS =
            REGISTER.register("compass", () -> IForgeContainerType.create(CompassMenu::new));
    private ModMenus() {}
}
