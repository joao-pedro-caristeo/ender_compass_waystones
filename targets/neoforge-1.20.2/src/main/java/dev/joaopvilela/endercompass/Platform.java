package dev.joaopvilela.endercompass;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.network.FriendlyByteBuf;
import java.util.function.Consumer;
public final class Platform {
    public static void openMenu(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> data) {
        net.neoforged.neoforge.network.NetworkHooks.openScreen(player, provider, data);
    }
}
