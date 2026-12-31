package dev.joaopvilela.endercompass.teleport;

import dev.joaopvilela.endercompass.component.CompassMemory;
import dev.joaopvilela.endercompass.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

/** Enchantment glyphs and sparkles on a saved destination block. */
public final class AnchorGlow {
    /** The moment a block is saved: a burst like an enchanting table. */
    public static void burst(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 70, 0, 0, 0, 1.2);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 16, .4, .4, .4, .02);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1f, 1.2f);
    }

    /** While a player holds the Compass, its active destination keeps a faint glow. */
    public static void hold(ServerPlayer player) {
        if (player.tickCount % 10 != 0) return;
        ServerLevel level = (ServerLevel) player.level();
        for (InteractionHand hand : InteractionHand.values()) {
            CompassMemory memory = player.getItemInHand(hand).get(ModComponents.MEMORY.get());
            if (memory == null || memory.activeAnchor().isEmpty()) continue;
            var anchor = memory.anchors().stream().filter(a -> a.id().equals(memory.activeAnchor().get())).findFirst().orElse(null);
            if (anchor == null || !anchor.dimension().equals(level.dimension().identifier())) continue;
            BlockPos pos = anchor.pos();
            if (player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 48 * 48) continue;
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 4, 0, 0, 0, 1.0);
            if (player.tickCount % 40 == 0) level.sendParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 1, .35, .35, .35, .01);
            return;
        }
    }

    private AnchorGlow() {}
}
