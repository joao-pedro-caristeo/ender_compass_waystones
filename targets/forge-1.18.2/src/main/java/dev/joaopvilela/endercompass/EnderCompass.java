package dev.joaopvilela.endercompass;
import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.network.ModPayloads;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import java.lang.reflect.Field;

@Mod(EnderCompass.MOD_ID)
public final class EnderCompass {
    public static final String MOD_ID = "endercompass";
    public EnderCompass() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModMenus.REGISTER.register(bus);
        bus.addListener(this::setup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        ModPayloads.register();
        MinecraftForge.EVENT_BUS.register(new CompassEvents());
    }
    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            setItemField(Items.COMPASS, "f_41370_", "maxStackSize", 1);
            setItemField(Items.COMPASS, "f_41371_", "maxDamage", ServerConfig.DEFAULT_COMPASS_DURABILITY);
            setItemField(Items.RECOVERY_COMPASS, "f_41370_", "maxStackSize", 1);
            if (Items.COMPASS.getMaxStackSize() != 1 || Items.COMPASS.getMaxDamage() != ServerConfig.DEFAULT_COMPASS_DURABILITY ||
                Items.RECOVERY_COMPASS.getMaxStackSize() != 1) throw new IllegalStateException("Vanilla compass properties were not applied");
        });
    }
    // Forge's access transformer removes final on these vanilla fields. The helper
    // resolves SRG names in production; Mojmap is the fallback for source runs.
    private static void setItemField(Item item, String srg, String named, int value) {
        try {
            Field field;
            try { field = ObfuscationReflectionHelper.findField(Item.class, srg); }
            catch (RuntimeException unavailable) { field = Item.class.getDeclaredField(named); }
            field.setAccessible(true);
            field.setInt(item, value);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot set vanilla compass " + named, error); }
    }
}
