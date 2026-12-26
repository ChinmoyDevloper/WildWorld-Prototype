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
 * Tall slender white-bark conifer with full foliage up to a pointed spire tip.
 * Straight birch trunk (stopping inside the upper crown so no bare pole sticks out),
 * layered dark spruce foliage, and subtle pale twig accents. Strictly vanilla blocks.
 */
public final class WhiteSpruceFeature implements Feature {
    public static final WhiteSpruceFeature INSTANCE = new WhiteSpruceFeature();
    public static final MapCodec<WhiteSpruceFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final BlockState TRUNK = Blocks.BIRCH_LOG.defaultBlockState();
    private static final BlockState TWIG = Blocks.DIORITE_WALL.defaultBlockState();
    private static final BlockState LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState();

    private WhiteSpruceFeature() {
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

        int height = 14 + random.nextInt(7); // 14..20 blocks
        if (!WildWorldFeatureSupport.isClearAbove(level, origin, height + 3)) {
            return false;
        }

        // Trunk stops 2 blocks below the crown apex so foliage always covers the top completely
        int trunkTop = height - 2;
        for (int y = 0; y <= trunkTop; y++) {
            WildWorldFeatureSupport.placeLog(level, origin.above(y), TRUNK);
        }

        // Layered narrow conifer crown with guaranteed foliage around upper trunk
        int crownStart = 4 + random.nextInt(2);
        for (int y = crownStart; y <= trunkTop; y++) {
            double progress = (double) (y - crownStart) / Math.max(1, trunkTop - crownStart);
            double maxRadius = (1.0 - progress) * 2.1 + 1.05;
            int phase = (y - crownStart) % 3;
            if (phase == 2 && progress < 0.85) {
                maxRadius = Math.max(1.05, maxRadius * 0.65);
            }
            int rCeil = Math.max(1, (int) Math.ceil(maxRadius));

            for (int dx = -rCeil; dx <= rCeil; dx++) {
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    double dist = Math.hypot(dx, dz);
                    if (dist > maxRadius + (random.nextFloat() - 0.5f) * 0.35) {
                        continue;
                    }
                    if (dist > maxRadius - 0.45 && dist > 1.2 && random.nextFloat() < 0.22f) {
                        continue;
                    }
                    WildWorldFeatureSupport.placeLeaf(level, origin.offset(dx, y, dz), LEAVES, Math.abs(dx) + Math.abs(dz));
                }
            }

            // Guarantee all 4 cardinal sides have leaves near the top of the trunk
            if (progress > 0.75) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    WildWorldFeatureSupport.placeLeaf(level, origin.offset(dir.getStepX(), y, dir.getStepZ()), LEAVES, 1);
                }
            }

            if (phase == 0 && progress < 0.6 && random.nextFloat() < 0.35f) {
                Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos stub = origin.offset(dir.getStepX(), y, dir.getStepZ());
                if (level.isInsideBuildHeight(stub.getY()) && WildWorldFeatureSupport.isReplaceable(level.getBlockState(stub))) {
                    level.setBlock(stub, TWIG, 2);
                }
            }
        }

        // Full tapered spire cap (3 blocks above trunkTop)
        int cap1 = trunkTop + 1;
        WildWorldFeatureSupport.placeLeaf(level, origin.above(cap1), LEAVES, 1);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            WildWorldFeatureSupport.placeLeaf(level, origin.offset(dir.getStepX(), cap1, dir.getStepZ()), LEAVES, 2);
        }
        WildWorldFeatureSupport.placeLeaf(level, origin.above(cap1 + 1), LEAVES, 2);
        WildWorldFeatureSupport.placeLeaf(level, origin.above(cap1 + 2), LEAVES, 3);
        return true;
    }
}
