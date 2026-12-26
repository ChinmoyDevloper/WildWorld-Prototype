package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Sweeping curved blossom tree using vanilla cherry logs and leaves for blossom_meadow.
 */
public final class BlossomTreeFeature implements Feature {
    public static final BlossomTreeFeature INSTANCE = new BlossomTreeFeature();
    public static final MapCodec<BlossomTreeFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final BlockState TRUNK = Blocks.CHERRY_LOG.defaultBlockState();
    private static final BlockState LEAVES = Blocks.CHERRY_LEAVES.defaultBlockState();

    private BlossomTreeFeature() {
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (WildWorldFeatureSupport.reserved(level, origin)) return false;
        if (WildWorldFeatureSupport.isUnderwater(level, origin)) {
            return false;
        }
        if (!WildWorldFeatureSupport.isSoilForTree(level.getBlockState(origin.below()))) {
            return false;
        }
        if (!WildWorldFeatureSupport.isGentleSlope(level, origin, 2, 2)) {
            return false;
        }

        int height = 7 + random.nextInt(4); // 7..10 blocks
        if (!WildWorldFeatureSupport.isClearAbove(level, origin, height)) {
            return false;
        }

        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos cursor = origin;
        for (int y = 0; y < height; y++) {
            if (y == 3 || y == 5) {
                cursor = cursor.relative(lean);
            }
            WildWorldFeatureSupport.placeLog(level, cursor.above(y), TRUNK);
        }

        BlockPos crown = cursor.above(height - 1);
        placeBlossomCloud(level, random, crown, 2.7 + random.nextDouble() * 0.6);
        BlockPos side = crown.relative(lean.getOpposite(), 2).below();
        WildWorldFeatureSupport.placeLog(level, side.below(), TRUNK);
        placeBlossomCloud(level, random, side, 2.0 + random.nextDouble() * 0.5);
        return true;
    }

    private static void placeBlossomCloud(WorldGenLevel level, RandomSource random, BlockPos center, double radius) {
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double d = Math.sqrt(dx * dx + (dy * 1.4) * (dy * 1.4) + dz * dz);
                    if (d > radius + (random.nextFloat() - 0.5f) * 0.5) {
                        continue;
                    }
                    WildWorldFeatureSupport.placeLeaf(level, center.offset(dx, dy, dz), LEAVES, Math.abs(dx) + Math.abs(dy) + Math.abs(dz));
                }
            }
        }
    }
}
