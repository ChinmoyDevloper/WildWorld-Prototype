package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.wildworld.worldgen.noise.WildWorldNoise;
import com.wildworld.worldgen.terrain.ChalkBay;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Finish each exposed face down to its lowest neighbour, not just the topmost block. */
public final class ChalkBayFeature implements Feature {
    public static final MapCodec<ChalkBayFeature> CODEC = MapCodec.unit(new ChalkBayFeature());

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (WildWorldFeatureSupport.reserved(level, origin)) return false;
        int x0 = origin.getX(), z0 = origin.getZ();
        if (ChalkBay.weight(x0 + 8, z0 + 8) < 0.65) return false;
        int[] heights = new int[18 * 18];
        for (int z = -1; z <= 16; z++) {
            for (int x = -1; x <= 16; x++) {
                heights[(z + 1) * 18 + x + 1] =
                        level.getHeight(Heightmap.Types.OCEAN_FLOOR, x0 + x, z0 + z) - 1;
            }
        }
        boolean changed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = z0; z < z0 + 16; z++) {
            for (int x = x0; x < x0 + 16; x++) {
                int i = (z - z0 + 1) * 18 + (x - x0 + 1);
                int y = heights[i];
                if (y < 59 || y > 128 || ChalkBay.weight(x, z) < 0.75) continue;
                int low = Math.min(Math.min(heights[i - 1], heights[i + 1]),
                        Math.min(heights[i - 18], heights[i + 18]));
                double grain = WildWorldNoise.noise2D(81, x * 0.14, z * 0.14);
                int bed = Math.max(58, Math.min(y - 1, low - 2));
                for (int h = y; h >= bed; h--) {
                    pos.set(x, h, z);
                    var old = level.getBlockState(pos);
                    if (!(old.is(Blocks.STONE) || old.is(Blocks.CALCITE) || old.is(Blocks.DIORITE)
                            || old.is(Blocks.GRAVEL) || old.is(Blocks.GRANITE) || old.is(Blocks.ANDESITE)
                            || old.is(Blocks.GRASS_BLOCK) || old.is(Blocks.DIRT) || old.is(Blocks.SAND))) continue;
                    int band = Math.floorMod(h + (int) (grain * 3), 17);
                    var material = band < 2 || grain < -0.48 ? Blocks.DIORITE : Blocks.CALCITE;
                    if (y - low <= 1) {
                        if (y <= 66) material = Blocks.SAND;
                        else material = h == y ? Blocks.GRASS_BLOCK : Blocks.DIRT;
                    }
                    if (!old.is(material)) {
                        level.setBlock(pos, material.defaultBlockState(), 2);
                        changed = true;
                    }
                }
            }
        }
        // Tall, slender trees on the far terrace leave the foreground shelves open.
        if (z0 < ChalkBay.Z - 245 && z0 > ChalkBay.Z - 370) {
            int x = x0 + 2 + random.nextInt(12), z = z0 + 2 + random.nextInt(12);
            int y = heights[(z - z0 + 1) * 18 + x - x0 + 1];
            if (y > 69 && y < 120 && level.getBlockState(pos.set(x, y, z)).is(Blocks.GRASS_BLOCK)) {
                int height = 10 + random.nextInt(8);
                for (int h = 1; h <= height + 2; h++)
                    if (!level.getBlockState(pos.set(x, y + h, z)).isAir()) return changed;
                for (int h = 1; h <= height; h++)
                    WildWorldFeatureSupport.placeLog(level, pos.set(x, y + h, z), Blocks.OAK_LOG.defaultBlockState());
                for (int h = 3; h <= height + 2; h++) {
                    int radius = h > height + 1 ? 0 : h >= height - 2 || h == 3 ? 1 : 2;
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            int d = Math.abs(dx) + Math.abs(dz);
                            if (d > radius || (d == 2 && random.nextInt(4) == 0)) continue;
                            if (level.getBlockState(pos.set(x + dx, y + h, z + dz)).isAir())
                                WildWorldFeatureSupport.placeLeaf(level, pos, Blocks.BIRCH_LEAVES.defaultBlockState(),
                                        d + Math.max(0, h - height));
                        }
                    }
                }
                changed = true;
            }
        }
        return changed;
    }
}
