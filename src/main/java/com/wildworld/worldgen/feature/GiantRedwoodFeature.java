package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.core.Direction;

/**
 * Tree 2 — Giant Redwood / Tall Pine.
 * Height 22–38 blocks, large straight 2x2 trunk tapering upward, sparse lower branches,
 * dense tiered upper crown for an old-growth forest look.
 */
public final class GiantRedwoodFeature implements Feature {
    public static final GiantRedwoodFeature INSTANCE = new GiantRedwoodFeature();
    public static final MapCodec<GiantRedwoodFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final BlockState TRUNK = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState WOOD = Blocks.SPRUCE_WOOD.defaultBlockState();
    private static final BlockState LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState();

    private GiantRedwoodFeature() {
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
        BlockState ground = level.getBlockState(origin.below());
        if (!WildWorldFeatureSupport.isSoilForTree(ground)) {
            return false;
        }
        if (!WildWorldFeatureSupport.isGentleSlope(level, origin, 2, 2)) {
            return false;
        }

        int height = 22 + random.nextInt(17); // 22..38 blocks
        if (!WildWorldFeatureSupport.isClearAbove(level, origin, height)) {
            return false;
        }

        // 1. Large straight 2x2 trunk lower half, tapering to 1x1 near upper crown
        int taperY = (int) (height * 0.58);
        for (int y = 0; y < height; y++) {
            if (y < taperY) {
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = 0; dz <= 1; dz++) {
                        WildWorldFeatureSupport.placeLog(level, origin.offset(dx, y, dz), TRUNK);
                    }
                }
            } else {
                WildWorldFeatureSupport.placeLog(level, origin.offset(0, y, 0), TRUNK);
            }
        }

        // Ground the 2x2 base and flared root buttresses
        int[][] buttresses = {
                {-1, 0}, {-1, 1}, {2, 0}, {2, 1},
                {0, -1}, {1, -1}, {0, 2}, {1, 2}
        };
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                WildWorldFeatureSupport.placeRootDown(level, origin.offset(dx, -1, dz), TRUNK, 4);
            }
        }
        for (int[] b : buttresses) {
            if (random.nextFloat() < 0.72f) {
                int bh = 1 + random.nextInt(3);
                for (int y = 0; y < bh; y++) {
                    WildWorldFeatureSupport.placeLog(level, origin.offset(b[0], y, b[1]), WOOD);
                }
                WildWorldFeatureSupport.placeRootDown(level, origin.offset(b[0], -1, b[1]), WOOD, 4);
            }
        }

        // 2. Sparse lower branches between 28% and 50% height
        int lowerStart = Math.max(6, (int) (height * 0.28));
        int crownStart = (int) (height * 0.44);
        for (int y = lowerStart; y < crownStart; y += 2 + random.nextInt(2)) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int len = 1 + random.nextInt(2);
            int baseX = dir.getStepX() > 0 ? 1 : 0;
            int baseZ = dir.getStepZ() > 0 ? 1 : 0;
            BlockState branchState = TRUNK.setValue(RotatedPillarBlock.AXIS, dir.getAxis());
            for (int s = 1; s <= len; s++) {
                BlockPos bp = origin.offset(baseX + dir.getStepX() * s, y, baseZ + dir.getStepZ() * s);
                WildWorldFeatureSupport.placeLog(level, bp, branchState);
                WildWorldFeatureSupport.placeLeaf(level, bp.above(), LEAVES, 1);
                WildWorldFeatureSupport.placeLeaf(level, bp.relative(dir.getClockWise()), LEAVES, 2);
                WildWorldFeatureSupport.placeLeaf(level, bp.relative(dir.getCounterClockWise()), LEAVES, 2);
            }
        }

        // 3. Dense upper crown with layered horizontal shelves
        int crownTop = height;
        for (int y = crownStart; y <= crownTop; y++) {
            double progress = (double) (y - crownStart) / Math.max(1, crownTop - crownStart);
            // Slightly fuller in the lower-mid crown, tapering sharply at the top
            double baseRadius = progress < 0.25
                    ? 2.6 + progress * 5.0
                    : (1.0 - progress) * 4.4 + 0.7;
            int phase = (y - crownStart) % 3;
            if (phase == 2) {
                baseRadius *= 0.65;
            }
            int rCeil = Math.max(1, (int) Math.ceil(baseRadius));
            int cx = y < taperY ? 0 : 0;
            int cz = y < taperY ? 0 : 0;

            for (int dx = -rCeil; dx <= rCeil + (y < taperY ? 1 : 0); dx++) {
                for (int dz = -rCeil; dz <= rCeil + (y < taperY ? 1 : 0); dz++) {
                    double dist = Math.hypot(dx - (y < taperY ? 0.5 : 0.0), dz - (y < taperY ? 0.5 : 0.0));
                    if (dist > baseRadius + (random.nextFloat() - 0.5f) * 0.55) {
                        continue;
                    }
                    int leafDist = (int) Math.round(dist) + 1;
                    WildWorldFeatureSupport.placeLeaf(level, origin.offset(cx + dx, y, cz + dz), LEAVES, leafDist);
                    if (phase == 0 && dist > baseRadius - 0.9 && random.nextFloat() < 0.45f) {
                        WildWorldFeatureSupport.placeLeaf(level, origin.offset(cx + dx, y - 1, cz + dz), LEAVES, leafDist + 1);
                    }
                }
            }
        }

        // Pointed redwood spire tip
        WildWorldFeatureSupport.placeLeaf(level, origin.offset(0, height + 1, 0), LEAVES, 1);
        WildWorldFeatureSupport.placeLeaf(level, origin.offset(0, height + 2, 0), LEAVES, 2);
        return true;
    }
}
