package com.wildworld.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Tree/Feature 4 — Natural Rock Clusters.
 * Irregular multi-boulder outcrops partially embedded into terrain,
 * using biome-appropriate vanilla stone, andesite, tuff, basalt, terracotta, and moss.
 */
public final class RockClusterFeature implements Feature {
    public static final MapCodec<RockClusterFeature> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.fieldOf("palette").forGetter(RockClusterFeature::palette)
            ).apply(instance, RockClusterFeature::new)
    );

    private final String palette;

    public RockClusterFeature(String palette) {
        this.palette = palette;
    }

    public String palette() {
        return palette;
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
        if (!WildWorldFeatureSupport.isGroundForRock(ground)) {
            return false;
        }

        BlockState[] blocks = paletteBlocks(palette);
        boolean allowMoss = "redwood".equals(palette) || "highlands".equals(palette);
        int boulders = 2 + random.nextInt(4); // 2..5 boulders per cluster

        for (int b = 0; b < boulders; b++) {
            int ox = b == 0 ? 0 : random.nextInt(7) - 3;
            int oz = b == 0 ? 0 : random.nextInt(7) - 3;
            BlockPos center = findSurfaceNear(level, origin.offset(ox, 0, oz));
            if (center == null || WildWorldFeatureSupport.isUnderwater(level, center)) {
                continue;
            }

            double rx = 1.2 + random.nextDouble() * 1.9;
            double ry = 0.9 + random.nextDouble() * 1.6;
            double rz = 1.2 + random.nextDouble() * 1.9;
            int cxMax = (int) Math.ceil(rx);
            int cyMax = (int) Math.ceil(ry);
            int czMax = (int) Math.ceil(rz);

            // Slightly embed each boulder downward into the slope
            int embedY = center.getY() - 1;
            for (int dx = -cxMax; dx <= cxMax; dx++) {
                for (int dz = -czMax; dz <= czMax; dz++) {
                    for (int dy = -2; dy <= cyMax; dy++) {
                        double nx = dx / rx;
                        double ny = dy / ry;
                        double nz = dz / rz;
                        double d = nx * nx + ny * ny + nz * nz;
                        if (d > 1.0 + (random.nextFloat() - 0.5f) * 0.35) {
                            continue;
                        }
                        BlockPos pos = new BlockPos(center.getX() + dx, embedY + dy, center.getZ() + dz);
                        if (!level.isInsideBuildHeight(pos.getY())) {
                            continue;
                        }
                        BlockState existing = level.getBlockState(pos);
                        if (!WildWorldFeatureSupport.isReplaceable(existing)
                                && (dy > 0 || !WildWorldFeatureSupport.isGroundForRock(existing))) {
                            continue;
                        }
                        BlockState chosen = blocks[random.nextInt(blocks.length)];
                        level.setBlock(pos, chosen, 2);

                        // Natural moss patch on top faces in humid biomes
                        if (allowMoss && dy >= cyMax - 1 && random.nextFloat() < 0.28f) {
                            BlockPos above = pos.above();
                            if (level.isInsideBuildHeight(above.getY()) && level.getBlockState(above).isAir()) {
                                level.setBlock(above, Blocks.MOSS_CARPET.defaultBlockState(), 2);
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    private static BlockPos findSurfaceNear(WorldGenLevel level, BlockPos approx) {
        for (int dy = 4; dy >= -4; dy--) {
            BlockPos check = approx.above(dy);
            if (!level.isInsideBuildHeight(check.getY()) || !level.isInsideBuildHeight(check.getY() - 1)) {
                continue;
            }
            if (WildWorldFeatureSupport.isReplaceable(level.getBlockState(check))
                    && WildWorldFeatureSupport.isGroundForRock(level.getBlockState(check.below()))) {
                return check;
            }
        }
        return null;
    }

    private static BlockState[] paletteBlocks(String palette) {
        return switch (palette) {
            case "arctic" -> new BlockState[]{
                    Blocks.BASALT.defaultBlockState(),
                    Blocks.SMOOTH_BASALT.defaultBlockState(),
                    Blocks.TUFF.defaultBlockState(),
                    Blocks.ANDESITE.defaultBlockState(),
                    Blocks.COBBLESTONE.defaultBlockState()
            };
            case "red_canyon" -> new BlockState[]{
                    Blocks.TERRACOTTA.defaultBlockState(),
                    Blocks.DYED_TERRACOTTA.orange().defaultBlockState(),
                    Blocks.DYED_TERRACOTTA.red().defaultBlockState(),
                    Blocks.DYED_TERRACOTTA.brown().defaultBlockState(),
                    Blocks.COARSE_DIRT.defaultBlockState()
            };
            case "redwood" -> new BlockState[]{
                    Blocks.STONE.defaultBlockState(),
                    Blocks.ANDESITE.defaultBlockState(),
                    Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                    Blocks.MOSS_BLOCK.defaultBlockState(),
                    Blocks.COBBLESTONE.defaultBlockState()
            };
            case "highlands" -> new BlockState[]{
                    Blocks.STONE.defaultBlockState(),
                    Blocks.ANDESITE.defaultBlockState(),
                    Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                    Blocks.TUFF.defaultBlockState(),
                    Blocks.COBBLESTONE.defaultBlockState()
            };
            default -> new BlockState[]{
                    Blocks.STONE.defaultBlockState(),
                    Blocks.ANDESITE.defaultBlockState(),
                    Blocks.TUFF.defaultBlockState(),
                    Blocks.COBBLESTONE.defaultBlockState()
            };
        };
    }
}
