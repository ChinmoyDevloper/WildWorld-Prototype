package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.wildworld.worldgen.biome.WildWorldBiomes;
import com.wildworld.worldgen.noise.WildWorldNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/** One shared attempt budget for mixed river groves and highland woodland. */
public final class GroveTreeFeature implements Feature {
    private static final GroveTreeFeature INSTANCE = new GroveTreeFeature();
    public static final MapCodec<GroveTreeFeature> CODEC = MapCodec.unit(INSTANCE);
    private static final Direction[] SIDES = Direction.values();

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (WildWorldFeatureSupport.reserved(level, origin)) return false;
        var biome = level.getBiome(origin);
        boolean hills = biome.is(WildWorldBiomes.GOLDEN_CONIFER_HIGHLANDS);
        if (!hills && !biome.is(WildWorldBiomes.LUSH_RIVER_VALLEY)) return false;

        // Broad seeded patches, with open ridges and denser lower slopes.
        double patch = WildWorldNoise.noise2D(level.getSeed() ^ 0x75CA1L,
                origin.getX() / 86.0, origin.getZ() / 86.0);
        double cover = WildWorldNoise.smoothstep(-0.32, 0.38, patch);
        double low = 1 - WildWorldNoise.smoothstep(94, 129, origin.getY());
        double chance = hills ? 0.035 + cover * (0.22 + low * 0.54) : 0.53 + cover * 0.47;
        if (random.nextDouble() >= chance) return false;
        // A random outward sample thins boundaries without scanning whole chunks.
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (!level.getBiome(origin.relative(side, 10)).equals(biome) && random.nextFloat() < 0.7f) return false;
        if (WildWorldFeatureSupport.isUnderwater(level, origin)
                || !WildWorldFeatureSupport.isSoilForTree(level.getBlockState(origin.below()))
                || !WildWorldFeatureSupport.isGentleSlope(level, origin, 2, hills ? 3 : 2)) return false;

        int roll = random.nextInt(100);
        boolean pine = hills && roll < 84;
        boolean poplar = !hills && roll < 10;
        boolean birch = !pine && !poplar && roll >= 72;
        int height = pine ? 14 + random.nextInt(8) : 11 + random.nextInt(7);
        if (origin.getY() + height + 1 > level.getMaxY()) return false;
        Set<BlockPos> logs = new LinkedHashSet<>();
        Set<BlockPos> leaves = new HashSet<>();
        for (int y = 0; y < height; y++) logs.add(origin.above(y));
        if (pine) {
            conifer(origin, height, random, logs, leaves);
        } else {
            broadleaf(origin, height, random, logs, leaves);
        }

        for (BlockPos pos : logs) {
            var state = level.getBlockState(pos);
            if (!WildWorldFeatureSupport.isReplaceable(state) || state.getBlock() instanceof LeavesBlock
                    || !state.getFluidState().isEmpty()) return false;
        }
        var wood = pine ? Blocks.SPRUCE_LOG : poplar ? Blocks.POPLAR_LOG : birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG;
        var foliage = pine ? Blocks.SPRUCE_LEAVES : birch ? Blocks.BIRCH_LEAVES : !poplar ? Blocks.OAK_LEAVES
                : random.nextBoolean() ? Blocks.RED_POPLAR_LEAVES : Blocks.ORANGE_POPLAR_LEAVES;
        for (BlockPos log : logs) WildWorldFeatureSupport.placeLog(level, log, wood.defaultBlockState());

        // Only grow through air connected to this skeleton, in increasing leaf distance.
        leaves.removeAll(logs);
        Set<BlockPos> frontier = logs;
        for (int d = 1; d <= 5 && !frontier.isEmpty(); d++) {
            Set<BlockPos> next = new LinkedHashSet<>();
            for (BlockPos pos : frontier) {
                for (Direction dir : SIDES) {
                    BlockPos p = pos.relative(dir);
                    if (leaves.remove(p) && level.getBlockState(p).isAir()) {
                        WildWorldFeatureSupport.placeLeaf(level, p, foliage.defaultBlockState(), d);
                        next.add(p);
                    }
                }
            }
            frontier = next;
        }
        return true;
    }

    private static void conifer(BlockPos base, int height, RandomSource random,
                                Set<BlockPos> logs, Set<BlockPos> leaves) {
        for (int y = 4; y < height; y += 2 + random.nextInt(2)) {
            BlockPos center = base.above(y);
            int radius = 1 + (height - y) * 4 / height;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int reach = Math.max(1, radius - random.nextInt(2));
                Direction bend = random.nextBoolean() ? dir.getClockWise() : dir.getCounterClockWise();
                for (int step = 1; step <= reach; step++) {
                    BlockPos p = center.relative(dir, step);
                    if (step < reach) logs.add(p);
                    leaves.add(p);
                    leaves.add(p.above());
                    leaves.add(p.relative(bend));
                    if (step < reach) leaves.add(p.relative(bend.getOpposite()));
                    if (step == reach && random.nextBoolean()) leaves.add(p.below());
                }
            }
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) leaves.add(base.above(height - 1).relative(dir));
        leaves.add(base.above(height));
        leaves.add(base.above(height + 1));
    }

    private static void broadleaf(BlockPos base, int height, RandomSource random,
                                  Set<BlockPos> logs, Set<BlockPos> leaves) {
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int i = 0; i < 5; i++) {
            BlockPos tip = base.above(height - 1);
            if (i < 4) {
                tip = base.above(height - 8 + i + random.nextInt(2));
                int reach = 2 + random.nextInt(3);
                for (int step = 0; step < reach; step++) {
                    tip = tip.relative(dir);
                    logs.add(tip);
                    if (step == 1) {
                        tip = tip.above();
                        logs.add(tip);
                    }
                }
                dir = dir.getClockWise();
            }
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++)
                    for (int y = -1; y <= 2; y++)
                        if (x*x + z*z + 1.5*y*y <= 4 + random.nextInt(4))
                            leaves.add(tip.offset(x, y, z));
        }
    }
}
