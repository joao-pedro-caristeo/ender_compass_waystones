package dev.joaopvilela.endercompass;

import dev.joaopvilela.endercompass.mixin.ItemAccessor;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.container.ContainerProviderRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.server.ServerTickCallback;
import net.fabricmc.fabric.api.network.ClientSidePacketRegistry;
import net.fabricmc.fabric.api.network.ServerSidePacketRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Items;

import java.util.ArrayList;

public final class EnderCompass implements ModInitializer {
    public static final ResourceLocation MENU = new ResourceLocation("endercompass", "compass");
    public static final ResourceLocation BUTTON = new ResourceLocation("endercompass", "button");

    @Override public void onInitialize() {
        ((ItemAccessor) Items.COMPASS).endercompass$setMaxStackSize(1);
        ((ItemAccessor) Items.COMPASS).endercompass$setMaxDamage(128);
        Platform.INSTANCE = new Platform() {
            @Override public void openMenu(ServerPlayer player, int slot, boolean management) {
                ContainerProviderRegistry.INSTANCE.openContainer(MENU, player, buf -> { buf.writeVarInt(slot); buf.writeBoolean(management); });
            }
            @Override public void sendButton(int id) {
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                buf.writeVarInt(id);
                ClientSidePacketRegistry.INSTANCE.sendToServer(BUTTON, buf);
            }
            @Override public MenuType<CompassMenu> menuType() { return null; }
        };
        ContainerProviderRegistry.INSTANCE.registerFactory(MENU, (syncId, id, player, buf) -> new CompassMenu(syncId, player.inventory, buf.readVarInt(), buf.readBoolean()));
        ServerSidePacketRegistry.INSTANCE.register(BUTTON, (context, buf) -> {
            int id = buf.readVarInt();
            context.getTaskQueue().execute(() -> { if (context.getPlayer() instanceof ServerPlayer) Core.button((ServerPlayer) context.getPlayer(), id); });
        });
        ServerTickCallback.EVENT.register(server -> { for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) Core.tick(p); });
        UseItemCallback.EVENT.register((player, level, hand) -> Core.use(player, hand)
                ? new InteractionResultHolder<>(InteractionResult.SUCCESS, player.getItemInHand(hand)) : new InteractionResultHolder<>(InteractionResult.PASS, player.getItemInHand(hand)));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> Core.useOnBlock(player, hand, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
    }
}
