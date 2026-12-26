package com.wildworld.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared placement safety helpers for WildWorld Phase C trees and rock clusters.
 * Keeps all modifications deterministic, chunk-boundary safe, and strictly vanilla blocks.
 */
public final class WildWorldFeatureSupport {
    private WildWorldFeatureSupport() {
    }

    public static boolean isSoilForTree(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.MUD);
    }

    public static boolean isAlpineGroundForTree(BlockState state) {
        return isSoilForTree(state)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.GRAVEL);
    }

    public static boolean isGroundForRock(BlockState state) {
        return state.getFluidState().isEmpty() && (isAlpineGroundForTree(state)
                || state.is(Blocks.STONE) || state.is(Blocks.GRANITE) || state.is(Blocks.DIORITE)
                || state.is(Blocks.ANDESITE) || state.is(Blocks.TUFF) || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND) || state.is(Blocks.TERRACOTTA) || state.is(Blocks.CALCITE));
    }

    // Query only references in the decorating chunk. Never force a neighbouring chunk load.
    public static boolean reserved(WorldGenLevel level, BlockPos origin) {
        return reserved(level,origin,true);
    }

    static boolean reserved(WorldGenLevel level,BlockPos origin,boolean branches) {
        if (!(level instanceof net.minecraft.server.level.WorldGenRegion region)) return false;
        var here = region.getCenter();
        // An origin just outside a settlement can still send branches into its edge.
        // Only read the reference maps of the already present 3x3 feature neighbourhood.
        if(branches)for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++) {
            if(a==0 && b==0)continue;
            var neighbor=region.getChunk(here.x()+a,here.z()+b,
                    net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_REFERENCES,false);
            if(neighbor!=null)for(var structure:neighbor.getAllReferences().keySet())
                if(structure instanceof com.wildworld.worldgen.village.Settlement)return true;
        }
        var manager = level.getLevel().structureManager().forWorldGenRegion(region);
        for (var start : manager.startsForStructure(here.x(), here.z(), structure -> true)) {
            var box = start.getBoundingBox();
            if(!branches) {
                if(box.isInside(origin) || box.isInside(origin.above()))return true;
                continue;
            }
            if (box.maxY() >= origin.getY()-12 && box.minY() <= origin.getY()+40
                    && box.intersects(origin.getX()-16, origin.getZ()-16, origin.getX()+16, origin.getZ()+16))
                return true;
        }
        return false;
    }

    public static boolean isReplaceable(BlockState state) {
        if (state.isAir()) {
            return true;
        }
        if (state.getBlock() instanceof LeavesBlock) {
            return true;
        }
        return state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.DANDELION)
                || state.is(Blocks.POPPY)
                || state.is(Blocks.BLUE_ORCHID)
                || state.is(Blocks.OXEYE_DAISY)
                || state.is(Blocks.CORNFLOWER)
                || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SWEET_BERRY_BUSH);
    }

    public static boolean isClearAbove(WorldGenLevel level, BlockPos origin, int requiredHeight) {
        int maxY = origin.getY() + requiredHeight + 2;
        if (origin.getY() < level.getMinY() + 1 || maxY >= level.getMaxY()) {
            return false;
        }
        for (int y = 0; y <= requiredHeight; y++) {
            BlockPos check = origin.above(y);
            BlockState state = level.getBlockState(check);
            if (!isReplaceable(state)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isUnderwater(WorldGenLevel level, BlockPos pos) {
        return !level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty();
    }

    /** Rejects sheer cliffs by comparing surrounding terrain heights at the given horizontal radius. */
    public static boolean isGentleSlope(WorldGenLevel level, BlockPos pos, int radius, int maxDrop) {
        int baseY = pos.getY();
        int[][] offsets = {{radius, 0}, {-radius, 0}, {0, radius}, {0, -radius}};
        for (int[] off : offsets) {
            int cx = pos.getX() + off[0];
            int cz = pos.getZ() + off[1];
            int foundY = baseY;
            boolean found = false;
            for (int dy = maxDrop + 2; dy >= -(maxDrop + 2); dy--) {
                BlockState state = level.getBlockState(new BlockPos(cx, baseY + dy, cz));
                if (!isReplaceable(state) && state.getFluidState().isEmpty()) {
                    foundY = baseY + dy + 1;
                    found = true;
                    break;
                }
            }
            if (!found || Math.abs(foundY - baseY) > maxDrop) {
                return false;
            }
        }
        return true;
    }

    public static void placeLog(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!level.isInsideBuildHeight(pos.getY())) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (isReplaceable(existing)) {
            level.setBlock(pos, state, 2);
        }
    }

    /** Grounds a root/buttress column downward until hitting solid ground (max 4 blocks). */
    public static void placeRootDown(WorldGenLevel level, BlockPos topPos, BlockState logState, int maxDepth) {
        BlockPos.MutableBlockPos cursor = topPos.mutable();
        for (int i = 0; i < maxDepth; i++) {
            if (!level.isInsideBuildHeight(cursor.getY())) {
                return;
            }
            BlockState existing = level.getBlockState(cursor);
            if (!isReplaceable(existing) || !existing.getFluidState().isEmpty()) {
                break;
            }
            level.setBlock(cursor, logState, 2);
            cursor.move(0, -1, 0);
        }
    }

    /**
     * Places a leaf block with explicit DISTANCE and PERSISTENT properties so foliage
     * never decays unexpectedly, while keeping inner leaves naturally decayable if desired.
     */
    public static void placeLeaf(WorldGenLevel level, BlockPos pos, BlockState baseLeaf, int approxDistFromLog) {
        if (!level.isInsideBuildHeight(pos.getY())) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (!existing.isAir() && !existing.is(Blocks.SNOW) && !isReplaceable(existing)) {
            return;
        }
        // Keep existing logs untouched
        if (existing.is(Blocks.SPRUCE_LOG) || existing.is(Blocks.BIRCH_LOG) || existing.is(Blocks.OAK_LOG)) {
            return;
        }
        int clampedDist = Math.max(1, Math.min(6, approxDistFromLog));
        boolean persistent = approxDistFromLog > 5;
        BlockState leafState = baseLeaf
                .setValue(LeavesBlock.DISTANCE, clampedDist)
                .setValue(LeavesBlock.PERSISTENT, persistent)
                .setValue(LeavesBlock.WATERLOGGED, false);
        level.setBlock(pos, leafState, 2);
    }
}
