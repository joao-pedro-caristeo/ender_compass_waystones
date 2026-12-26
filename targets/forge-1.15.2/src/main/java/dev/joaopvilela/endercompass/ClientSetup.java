package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.client.CompassScreen;
import dev.joaopvilela.endercompass.client.Needle;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

final class ClientSetup {
    static void run() {
        MenuScreens.register(EnderCompass.TYPE, CompassScreen::new);
        Needle.install();
        MinecraftForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> Core.tooltip(event.getItemStack(), event.getToolTip()));
    }
    private ClientSetup() {}
}
