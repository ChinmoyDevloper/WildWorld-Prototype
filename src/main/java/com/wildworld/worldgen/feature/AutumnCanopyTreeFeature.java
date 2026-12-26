package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Tall branching autumn canopy tree using vanilla dark oak and occasional birch.
 */
public final class AutumnCanopyTreeFeature implements Feature {
    public static final AutumnCanopyTreeFeature INSTANCE = new AutumnCanopyTreeFeature();
    public static final MapCodec<AutumnCanopyTreeFeature> CODEC = MapCodec.unit(INSTANCE);

    private static final Direction[] NEIGHBORS = Direction.values();
    private static final BlockState TRUNK = Blocks.DARK_OAK_LOG.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState();
    private static final BlockState BIRCH_LEAVES = Blocks.BIRCH_LEAVES.defaultBlockState();

    private AutumnCanopyTreeFeature() {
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

        boolean birch = random.nextInt(6) == 0;
        int height = 12 + random.nextInt(7);
        if (origin.getY() + height + 1 > level.getMaxY()) {
            return false;
        }

        // Plan the skeleton before writing so a blocked limb cannot leave a partial tree.
        Set<BlockPos> logs = new LinkedHashSet<>();
        Set<BlockPos> crown = new HashSet<>();
        for (int y = 0; y < height; y++) {
            logs.add(origin.above(y));
        }
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int branches = birch ? 3 : 4;
        for (int i = 0; i < branches; i++) {
            int length = 3 + random.nextInt(3);
            BlockPos tip = origin.above(height - (birch ? 8 : 9) + 2 * i + random.nextInt(2));
            Direction bend = random.nextBoolean() ? dir.getClockWise() : dir.getCounterClockWise();
            int turn = 1 + random.nextInt(length - 2);
            for (int step = 0; step < length; step++) {
                tip = tip.relative(step == turn ? bend : dir);
                logs.add(tip);
                if (step == length - 2) {
                    tip = tip.above();
                    logs.add(tip);
                }
            }
            addCluster(crown, random, tip, birch ? 1.7 : 2.0);
            dir = dir.getClockWise();
        }
        addCluster(crown, random, origin.above(height - 1), birch ? 2.0 : 2.4);
        for (BlockPos pos : logs) {
            BlockState state = level.getBlockState(pos);
            if (!WildWorldFeatureSupport.isReplaceable(state) || state.getBlock() instanceof LeavesBlock
                    || !state.getFluidState().isEmpty()) {
                return false;
            }
        }

        BlockState wood = birch ? Blocks.BIRCH_LOG.defaultBlockState() : TRUNK;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos root = origin.relative(side);
            if (!birch && random.nextBoolean() && level.getBlockState(root).isAir()
                    && WildWorldFeatureSupport.isSoilForTree(level.getBlockState(root.below()))) {
                WildWorldFeatureSupport.placeLog(level, root, wood);
            }
        }
        for (BlockPos pos : logs) {
            WildWorldFeatureSupport.placeLog(level, pos, wood);
        }

        // Grow only connected leaves, in distance order. Never replace neighbouring foliage.
        crown.removeAll(logs);
        Set<BlockPos> frontier = logs;
        for (int distance = 1; distance <= 5 && !frontier.isEmpty(); distance++) {
            Set<BlockPos> next = new LinkedHashSet<>();
            for (BlockPos pos : frontier) {
                for (Direction side : NEIGHBORS) {
                    BlockPos leaf = pos.relative(side);
                    if (crown.remove(leaf) && level.getBlockState(leaf).isAir()) {
                        WildWorldFeatureSupport.placeLeaf(level, leaf, birch ? BIRCH_LEAVES : OAK_LEAVES, distance);
                        next.add(leaf);
                    }
                }
            }
            frontier = next;
        }
        return true;
    }

    private static void addCluster(Set<BlockPos> crown, RandomSource random, BlockPos center, double radius) {
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    double edge = radius + random.nextDouble() * 0.6 - 0.2;
                    if (x * x + 1.55 * y * y + z * z <= edge * edge) {
                        crown.add(center.offset(x, y, z));
                    }
                }
            }
        }
    }
}
