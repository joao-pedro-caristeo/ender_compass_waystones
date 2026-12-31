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
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The enchantment glint on a saved destination block. A vanilla item display of the same block,
 * with the glint switched on, sits over it at full brightness. No client code, so every loader shares it.
 */
public final class AnchorGlow {
    /** Overlay entities carry this in the high half of their UUID; the low half encodes dimension and block. */
    private static final long MARK = 0x45434F4D50415353L;
    /** Glint overlays wanted now: overlay UUID -> game tick when it ends. */
    private static final Map<UUID, Long> GLINTS = new HashMap<>();

    /** The moment a block is saved: 1.5 s of glint, glyphs and the enchanting sound. */
    public static void burst(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 70, 0, 0, 0, 1.2);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 16, .4, .4, .4, .02);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1f, 1.2f);
        glint(level, pos, 30);
    }

    /** While a player holds the Compass, its active destination keeps the glint. */
    public static void hold(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        if (player.tickCount % 20 == 0) sweep(level, player);
        if (player.tickCount % 5 != 0) return;
        for (InteractionHand hand : InteractionHand.values()) {
            CompassMemory memory = player.getItemInHand(hand).get(ModComponents.MEMORY.get());
            if (memory == null || memory.activeAnchor().isEmpty()) continue;
            var anchor = memory.anchors().stream().filter(a -> a.id().equals(memory.activeAnchor().get())).findFirst().orElse(null);
            if (anchor == null || !anchor.dimension().equals(level.dimension().identifier())) continue;
            BlockPos pos = anchor.pos();
            if (player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 48 * 48) continue;
            var state = level.getBlockState(pos);
            if (!state.is(Blocks.LODESTONE) && !state.is(Blocks.RESPAWN_ANCHOR)) continue;
            glint(level, pos, 15);
            if (player.tickCount % 20 == 0) level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 3, 0, 0, 0, 1.0);
            return;
        }
    }

    private static UUID id(ServerLevel level, BlockPos pos) { return new UUID(MARK, pos.asLong() * 31 + level.dimension().toString().hashCode()); }

    private static void glint(ServerLevel level, BlockPos pos, int ticks) {
        UUID id = id(level, pos);
        long until = level.getGameTime() + ticks;
        Long current = GLINTS.get(id);
        GLINTS.put(id, current == null ? until : Math.max(current, until));
        if (level.getEntity(id) != null) return;
        String block = level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR) ? "respawn_anchor" : "lodestone";
        String command = String.format(Locale.ROOT, "summon minecraft:item_display %.2f %.2f %.2f {item:{id:\"minecraft:%s\",count:1,"
                + "components:{\"minecraft:enchantment_glint_override\":true}},brightness:{sky:15,block:15},"
                + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.01f,1.01f,1.01f]},"
                + "UUID:[I;%d,%d,%d,%d]}", pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, block,
                (int) (id.getMostSignificantBits() >> 32), (int) id.getMostSignificantBits(),
                (int) (id.getLeastSignificantBits() >> 32), (int) id.getLeastSignificantBits());
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
    }

    /** Removes overlays whose time ran out, and any left from an earlier session. */
    private static void sweep(ServerLevel level, ServerPlayer player) {
        long now = level.getGameTime();
        for (Display.ItemDisplay e : level.getEntitiesOfClass(Display.ItemDisplay.class, player.getBoundingBox().inflate(64),
                d -> d.getUUID().getMostSignificantBits() == MARK)) {
            Long until = GLINTS.get(e.getUUID());
            if (until == null || until <= now) { e.discard(); GLINTS.remove(e.getUUID()); }
        }
    }

    private AnchorGlow() {}
}
