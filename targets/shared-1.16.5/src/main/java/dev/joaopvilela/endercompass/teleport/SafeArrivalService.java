package dev.joaopvilela.endercompass.teleport;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

import java.util.Optional;

public final class SafeArrivalService {
    public static Optional<BlockPos> find(ServerLevel level, BlockPos anchor, int radius) {
        for (int y = 1; y <= 3; y++) {
            for (int r = 0; r <= radius; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                BlockPos feet = anchor.offset(x, y, z);
                if (safe(level, feet)) return Optional.of(feet);
            }
        }
        return Optional.empty();
    }
    private static boolean safe(ServerLevel level, BlockPos feet) {
        var floor = level.getBlockState(feet.below());
        var body = level.getBlockState(feet);
        var head = level.getBlockState(feet.above());
        if (!floor.isCollisionShapeFullBlock(level, feet.below()) || !body.getCollisionShape(level, feet).isEmpty() || !head.getCollisionShape(level, feet.above()).isEmpty()) return false;
        return !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.CACTUS) && !floor.is(Blocks.FIRE)
                && !body.is(Blocks.LAVA) && !body.is(Blocks.POWDER_SNOW) && !body.is(BlockTags.FIRE);
    }
    private SafeArrivalService() {}
}
