package dev.joaopvilela.endercompass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;

/** What each loader provides: opening the menu with extra data and sending a menu button to the server. */
public abstract class Platform {
    public static Platform INSTANCE;
    public abstract void openMenu(ServerPlayer player, int slot, boolean management);
    public abstract void sendButton(int id);
    public abstract MenuType<CompassMenu> menuType();
}
