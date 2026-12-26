package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.common.ButtonMessage;
import dev.joaopvilela.endercompass.common.CompassContainer;
import dev.joaopvilela.endercompass.common.Logic;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = EnderCompass.ID, name = "Ender Compass Waystones", version = "1.1.1", acceptedMinecraftVersions = "[1.12.2]")
public final class EnderCompass {
    public static final String ID = "endercompass";
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(ID);

    @Mod.Instance(ID) public static EnderCompass INSTANCE;

    @SidedProxy(clientSide = "dev.joaopvilela.endercompass.client.ClientProxy", serverSide = "dev.joaopvilela.endercompass.EnderCompass$CommonProxy")
    public static CommonProxy PROXY;

    @Config(modid = ID, name = "endercompass-server")
    public static final class Settings {
        @Config.Comment("Destinations each Compass can remember.")
        @Config.RangeInt(min = 1, max = 64)
        public static int maxAnchors = 8;
    }

    public static class CommonProxy {
        public void preInit() {}
        public Object clientGui(EntityPlayer player, int slot, boolean management) { return null; }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // The vanilla Compass gains durability and stops stacking, as on newer versions.
        Items.COMPASS.setMaxDamage(128);
        Items.COMPASS.setMaxStackSize(1);
        NET.registerMessage(ButtonMessage.Handler.class, ButtonMessage.class, 0, Side.SERVER);
        PROXY.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new Logic());
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new IGuiHandler() {
            @Override public Object getServerGuiElement(int id, EntityPlayer player, World world, int slot, int management, int unused) {
                return new CompassContainer(player, slot, management == 1);
            }
            @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int slot, int management, int unused) {
                return PROXY.clientGui(player, slot, management == 1);
            }
        });
    }
}
