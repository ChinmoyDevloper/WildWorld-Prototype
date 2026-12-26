package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Tree 1 — Layered Alpine Conifer.
 * Features flared root buttresses, straight tapered trunk, layered drooping branch skirts,
 * and a narrow pointed crown with natural height/width variation.
 */
public final class AlpineConiferFeature implements Feature {
    public static final AlpineConiferFeature INSTANCE = new AlpineConiferFeature();
    public static final MapCodec<AlpineConiferFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final BlockState TRUNK = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState ROOT = Blocks.SPRUCE_WOOD.defaultBlockState();
    private static final BlockState SPRUCE_LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState();

    private AlpineConiferFeature() {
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
        if (!WildWorldFeatureSupport.isAlpineGroundForTree(ground)) {
            return false;
        }
        if (!WildWorldFeatureSupport.isGentleSlope(level, origin, 2, 3)) {
            return false;
        }

        int height = 13 + random.nextInt(9); // 13..21 blocks
        if (!WildWorldFeatureSupport.isClearAbove(level, origin, height)) {
            return false;
        }

        // 1. Flared roots and buttresses grounded to terrain
        int[][] rootOffsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] off : rootOffsets) {
            if (random.nextFloat() < 0.85f) {
                int buttressH = 1 + (random.nextFloat() < 0.45f ? 1 : 0);
                for (int y = 0; y < buttressH; y++) {
                    WildWorldFeatureSupport.placeLog(level, origin.offset(off[0], y, off[1]), ROOT);
                }
                WildWorldFeatureSupport.placeRootDown(level, origin.offset(off[0], -1, off[1]), ROOT, 4);
            }
        }
        // Subtle outer root toes on 2 random sides
        for (int[] off : rootOffsets) {
            if (random.nextFloat() < 0.35f) {
                WildWorldFeatureSupport.placeRootDown(level, origin.offset(off[0] * 2, 0, off[1] * 2), ROOT, 3);
            }
        }

        // 2. Straight tapered trunk
        for (int y = 0; y < height; y++) {
            WildWorldFeatureSupport.placeLog(level, origin.offset(0, y, 0), TRUNK);
        }

        // 3. Multiple layered, drooping branch skirts narrowing upward
        int skirtStart = 3 + random.nextInt(2);
        int topIndex = height - 1;
        for (int y = skirtStart; y <= topIndex; y++) {
            double progress = (double) (y - skirtStart) / Math.max(1, topIndex - skirtStart);
            // Alternate wider and slightly tucked layers for a crisp tiered alpine silhouette
            int layerPhase = (y - skirtStart) % 3;
            double maxRadius = (1.0 - progress) * 3.4 + 0.6;
            if (layerPhase == 2) {
                maxRadius *= 0.55;
            } else if (layerPhase == 0) {
                maxRadius *= 1.12;
            }
            int rCeil = Math.max(1, (int) Math.ceil(maxRadius));

            for (int dx = -rCeil; dx <= rCeil; dx++) {
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    double dist = Math.hypot(dx, dz);
                    if (dist > maxRadius + (random.nextFloat() - 0.5f) * 0.45) {
                        continue;
                    }
                    // Subtle oak accent on outer lower/mid tips for sunlit texture
                    BlockState leaf = (progress < 0.65 && dist > maxRadius * 0.65 && random.nextFloat() < 0.16f)
                            ? OAK_LEAVES
                            : SPRUCE_LEAVES;
                    int leafDist = Math.abs(dx) + Math.abs(dz);
                    WildWorldFeatureSupport.placeLeaf(level, origin.offset(dx, y, dz), leaf, leafDist);

                    // Drooping branch skirt tips on wider tiers
                    if (layerPhase == 0 && dist >= maxRadius - 0.85 && y > skirtStart && random.nextFloat() < 0.68f) {
                        WildWorldFeatureSupport.placeLeaf(level, origin.offset(dx, y - 1, dz), leaf, leafDist + 1);
                    }
                }
            }
        }

        // 4. Narrow pointed crown spire
        WildWorldFeatureSupport.placeLeaf(level, origin.offset(0, height, 0), SPRUCE_LEAVES, 1);
        WildWorldFeatureSupport.placeLeaf(level, origin.offset(0, height + 1, 0), SPRUCE_LEAVES, 2);
        if (random.nextBoolean()) {
            WildWorldFeatureSupport.placeLeaf(level, origin.offset(0, height + 2, 0), SPRUCE_LEAVES, 3);
        }

        return true;
    }
}
