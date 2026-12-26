package dev.joaopvilela.endercompass;
import dev.joaopvilela.endercompass.teleport.TeleportChannelService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.bus.api.SubscribeEvent;

public final class CompassEvents {
    @SubscribeEvent public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) CompassService.tick(player);
    }
    @SubscribeEvent public void damaged(LivingDamageEvent event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof Player player) TeleportChannelService.cancel(player);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event) { TeleportChannelService.cancel(event.getEntity()); }
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { TeleportChannelService.cancel(event.getEntity()); }
    @SubscribeEvent public void use(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && CompassService.use(player, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
    @SubscribeEvent public void registerAnchor(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && CompassService.registerAnchor(player, event.getHand(), event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
    @SubscribeEvent public void breakAnchor(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) CompassService.breakAnchor(level, event.getPos(), event.getState());
    }
    @SubscribeEvent public void tooltip(ItemTooltipEvent event) { CompassService.tooltip(event.getItemStack(), event.getToolTip()); }
}
