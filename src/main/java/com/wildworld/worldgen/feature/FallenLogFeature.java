package com.wildworld.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Geophilic-inspired fallen log ground detail with moss carpets and occasional mushrooms.
 * Vanilla blocks only, deterministic, chunk-boundary safe.
 */
public final class FallenLogFeature implements Feature {
    public static final MapCodec<FallenLogFeature> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.fieldOf("wood").forGetter(FallenLogFeature::wood)
            ).apply(instance, FallenLogFeature::new)
    );

    private final String wood;

    public FallenLogFeature(String wood) {
        this.wood = wood;
    }

    public String wood() {
        return wood;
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

        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int len = 3 + random.nextInt(4); // 3..6 blocks
        BlockState log = logForWood(wood).setValue(RotatedPillarBlock.AXIS, dir.getAxis());
        boolean allowMoss = !"charred".equals(wood);

        for (int i = 0; i < len; i++) {
            BlockPos pos = origin.relative(dir, i);
            if (!level.isInsideBuildHeight(pos.getY())) {
                break;
            }
            BlockState below = level.getBlockState(pos.below());
            if (!WildWorldFeatureSupport.isGroundForRock(below)) {
                break;
            }
            if (!WildWorldFeatureSupport.isReplaceable(level.getBlockState(pos))) {
                break;
            }
            level.setBlock(pos, log, 2);

            BlockPos above = pos.above();
            if (level.isInsideBuildHeight(above.getY()) && level.getBlockState(above).isAir()) {
                if (allowMoss && random.nextFloat() < 0.35f) {
                    level.setBlock(above, Blocks.MOSS_CARPET.defaultBlockState(), 2);
                } else if (allowMoss && random.nextFloat() < 0.14f) {
                    level.setBlock(above, Blocks.BROWN_MUSHROOM.defaultBlockState(), 2);
                }
            }
        }
        return true;
    }

    private static BlockState logForWood(String wood) {
        return switch (wood) {
            case "spruce" -> Blocks.SPRUCE_LOG.defaultBlockState();
            case "birch" -> Blocks.BIRCH_LOG.defaultBlockState();
            case "dark_oak" -> Blocks.DARK_OAK_LOG.defaultBlockState();
            case "charred" -> Blocks.BASALT.defaultBlockState();
            default -> Blocks.OAK_LOG.defaultBlockState();
        };
    }
}
