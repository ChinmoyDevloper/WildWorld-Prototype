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
 * Tree 3 — Branching Birch / Aspen.
 * Flared birch base, slightly curved branching trunk, angled side branches,
 * and airy rounded leaf clusters matching the birch reference silhouette.
 */
public final class BranchingBirchFeature implements Feature {
    public static final BranchingBirchFeature INSTANCE = new BranchingBirchFeature();
    public static final MapCodec<BranchingBirchFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final BlockState TRUNK = Blocks.BIRCH_LOG.defaultBlockState();
    private static final BlockState BIRCH_LEAVES = Blocks.BIRCH_LEAVES.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState();

    private BranchingBirchFeature() {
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

        int height = 9 + random.nextInt(6); // 9..14 blocks
        if (!WildWorldFeatureSupport.isClearAbove(level, origin, height)) {
            return false;
        }

        // Subtle flared birch base
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() < 0.45f) {
                BlockPos rootPos = origin.relative(dir);
                int rootH = random.nextFloat() < 0.35f ? 2 : 1;
                for (int y = 0; y < rootH; y++) {
                    WildWorldFeatureSupport.placeLog(level, rootPos.above(y), TRUNK);
                }
                WildWorldFeatureSupport.placeRootDown(level, rootPos.below(), TRUNK, 3);
            }
        }

        // Slightly curving main trunk
        int tx = 0;
        int tz = 0;
        int curveY = 4 + random.nextInt(3);
        int curveDx = random.nextInt(3) - 1;
        int curveDz = random.nextInt(3) - 1;
        BlockPos topPos = origin;

        for (int y = 0; y < height; y++) {
            if (y == curveY && random.nextFloat() < 0.65f) {
                tx += curveDx;
                tz += curveDz;
            }
            BlockPos pos = origin.offset(tx, y, tz);
            WildWorldFeatureSupport.placeLog(level, pos, TRUNK);
            topPos = pos;

            // Angled side branches from mid-trunk upward
            if (y >= 4 && y <= height - 3 && random.nextFloat() < 0.48f) {
                Direction branchDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int bx = pos.getX();
                int by = pos.getY();
                int bz = pos.getZ();
                int branchLen = 2 + random.nextInt(2);
                for (int s = 1; s <= branchLen; s++) {
                    bx += branchDir.getStepX();
                    bz += branchDir.getStepZ();
                    if (s >= 2 || random.nextBoolean()) {
                        by += 1;
                    }
                    BlockPos bp = new BlockPos(bx, by, bz);
                    WildWorldFeatureSupport.placeLog(level, bp, TRUNK);
                    if (s == branchLen) {
                        placeAiryCluster(level, random, bp, 1.85 + random.nextDouble() * 0.65);
                    }
                }
            }
        }

        // Main rounded airy crown around the trunk apex
        placeAiryCluster(level, random, topPos, 2.3 + random.nextDouble() * 0.5);
        placeAiryCluster(level, random, topPos.below(2).offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1), 1.9);
        return true;
    }

    private static void placeAiryCluster(WorldGenLevel level, RandomSource random, BlockPos center, double radius) {
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double dist = Math.sqrt(dx * dx + (dy * 1.15) * (dy * 1.15) + dz * dz);
                    if (dist > radius + (random.nextFloat() - 0.5f) * 0.5) {
                        continue;
                    }
                    // Skip some outer voxels for an airy, sunlit birch canopy
                    if (dist > radius - 0.55 && random.nextFloat() < 0.34f) {
                        continue;
                    }
                    BlockState leaf = random.nextFloat() < 0.22f ? OAK_LEAVES : BIRCH_LEAVES;
                    int leafDist = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    WildWorldFeatureSupport.placeLeaf(level, center.offset(dx, dy, dz), leaf, leafDist);
                }
            }
        }
    }
}
