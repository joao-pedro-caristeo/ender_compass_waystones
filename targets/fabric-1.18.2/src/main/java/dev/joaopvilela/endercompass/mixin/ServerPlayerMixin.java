package dev.joaopvilela.endercompass.mixin;
import dev.joaopvilela.endercompass.teleport.TeleportChannelService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "hurt", at = @At("RETURN"))
    private void endercompass$cancelChannel(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (amount > 0 && cir.getReturnValueZ()) TeleportChannelService.cancel((Player) (Object) this);
    }
}
