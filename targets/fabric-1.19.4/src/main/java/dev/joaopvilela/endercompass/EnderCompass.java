package dev.joaopvilela.endercompass;
import dev.joaopvilela.endercompass.config.ServerConfig;
import dev.joaopvilela.endercompass.mixin.ItemAccessor;
import dev.joaopvilela.endercompass.registry.ModMenus;
import dev.joaopvilela.endercompass.teleport.TeleportChannelService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Items;

public final class EnderCompass implements ModInitializer {
    public static final String MOD_ID = "endercompass";
    @Override public void onInitialize() {
        ((ItemAccessor) Items.COMPASS).endercompass$setMaxStackSize(1);
        ((ItemAccessor) Items.COMPASS).endercompass$setMaxDamage(ServerConfig.DEFAULT_COMPASS_DURABILITY);
        ((ItemAccessor) Items.RECOVERY_COMPASS).endercompass$setMaxStackSize(1);
        ModMenus.init();
        ServerLifecycleEvents.SERVER_STARTING.register(ServerConfig::load);
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(CompassService::tick));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TeleportChannelService.cancel(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> TeleportChannelService.cancel(player));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            var stack = player.getItemInHand(hand);
            if (player.isSpectator() || !CompassService.compatible(stack)) return InteractionResultHolder.pass(stack);
            if (player instanceof ServerPlayer server) CompassService.use(server, hand);
            return InteractionResultHolder.success(stack);
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator() || !CompassService.handlesBlock(player, hand, hit.getBlockPos())) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) CompassService.registerAnchor(server, hand, hit.getBlockPos());
            return InteractionResult.SUCCESS;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerLevel server) CompassService.breakAnchor(server, pos, state);
        });
    }
}
