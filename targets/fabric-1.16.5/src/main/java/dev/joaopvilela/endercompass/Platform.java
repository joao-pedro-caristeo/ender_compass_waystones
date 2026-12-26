package dev.joaopvilela.endercompass;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import java.util.function.Consumer;
public final class Platform {
    public static void openMenu(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> data) {
        player.openMenu(new ExtendedScreenHandlerFactory() {
            public void writeScreenOpeningData(ServerPlayer p, FriendlyByteBuf buf) { data.accept(buf); }
            public Component getDisplayName() { return provider.getDisplayName(); }
            public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) { return provider.createMenu(id, inv, p); }
        });
    }
}
