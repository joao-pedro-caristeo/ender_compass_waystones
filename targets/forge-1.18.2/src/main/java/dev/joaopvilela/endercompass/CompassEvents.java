package dev.joaopvilela.endercompass;
import dev.joaopvilela.endercompass.teleport.TeleportChannelService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class CompassEvents {
    @SubscribeEvent public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) CompassService.tick(player);
    }
    @SubscribeEvent public void damaged(LivingDamageEvent event) {
        if (event.getAmount() > 0 && event.getEntityLiving() instanceof Player player) TeleportChannelService.cancel(player);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event) { TeleportChannelService.cancel(event.getPlayer()); }
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { TeleportChannelService.cancel(event.getPlayer()); }
    @SubscribeEvent public void use(PlayerInteractEvent.RightClickItem event) {
        if (event.getPlayer() instanceof ServerPlayer player && CompassService.use(player, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
    @SubscribeEvent public void registerAnchor(PlayerInteractEvent.RightClickBlock event) {
        if (event.getPlayer() instanceof ServerPlayer player && CompassService.registerAnchor(player, event.getHand(), event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }
    @SubscribeEvent public void breakAnchor(BlockEvent.BreakEvent event) {
        if (event.getWorld() instanceof ServerLevel level) CompassService.breakAnchor(level, event.getPos(), event.getState());
    }
    @SubscribeEvent public void tooltip(ItemTooltipEvent event) { CompassService.tooltip(event.getItemStack(), event.getToolTip()); }
}
