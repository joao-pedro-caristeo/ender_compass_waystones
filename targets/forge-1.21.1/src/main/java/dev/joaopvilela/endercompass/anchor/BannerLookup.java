package dev.joaopvilela.endercompass.anchor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerBlockEntity;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class BannerLookup {
    public static Optional<BannerBlockEntity> named(Level level, BlockPos origin, int radius) {
        return BlockPos.betweenClosedStream(origin.offset(-radius, -radius, -radius), origin.offset(radius, radius, radius))
                .map(level::getBlockEntity).filter(BannerBlockEntity.class::isInstance).map(BannerBlockEntity.class::cast)
                .filter(b -> b.hasCustomName()).min(Comparator
                        .comparingDouble((BannerBlockEntity b) -> b.getBlockPos().distSqr(origin))
                        .thenComparingLong(b -> b.getBlockPos().asLong()));
    }
    private BannerLookup() {}
}
