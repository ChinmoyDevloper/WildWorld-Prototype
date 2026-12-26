package com.wildworld.worldgen.feature;

import com.mojang.serialization.MapCodec;
import com.wildworld.worldgen.WildWorldDensityFunctions;
import com.wildworld.worldgen.biome.WildWorldBiomeSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Inset a shallow stream into the actual surface above the global water plane.
 * Never stack water in air over a ravine, or write beyond the decorating chunk. */
public final class ChannelFeature implements Feature {
    public static final MapCodec<ChannelFeature> CODEC=MapCodec.unit(new ChannelFeature());
    @Override public MapCodec<? extends Feature> codec(){return CODEC;}

    @Override public boolean place(WorldGenLevel level,ChunkGenerator generator,RandomSource random,BlockPos origin){
        if(!(generator.getBiomeSource() instanceof WildWorldBiomeSource))return false;
        var sampler=WildWorldDensityFunctions.channel(level.getLevel().getChunkSource().randomState());
        boolean changed=false;
        for(int x=origin.getX();x<origin.getX()+16;x++)for(int z=origin.getZ();z<origin.getZ()+16;z++){
            int y=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z)-1;
            if(y<59)continue;
            float expected=sampler.sampleValue(SamplerContext.EMPTY_UNCACHED,x,0,z);
            if(expected<=0 || y<expected-6 || y>expected+9)continue;
            // Adjacent decorators may have already scattered small flowers onto this
            // column. Peel only a single removable surface plant above natural soil.
            var surface=new BlockPos(x,y,z);
            // WORLD_SURFACE_WG can lag one block behind a neighbouring decoration pass.
            if(!level.getBlockState(surface.above()).isAir())surface=surface.above();
            var cover=level.getBlockState(surface);
            boolean plant=cover.is(Blocks.SHORT_GRASS) || cover.is(Blocks.WILDFLOWERS)
                    || cover.is(Blocks.FERN) || cover.is(Blocks.DANDELION) || cover.is(Blocks.POPPY);
            var pos=plant ? surface.below() : surface;
            if(WildWorldFeatureSupport.reserved(level,pos,false))continue;
            var top=level.getBlockState(pos);
            boolean natural=WildWorldFeatureSupport.isGroundForRock(top) || top.is(Blocks.CLAY)
                    || top.is(Blocks.BASALT) || top.is(Blocks.SMOOTH_BASALT);
            if(!plant && surface.getY()!=y)continue;
            if(!natural || !level.getBlockState(pos.below()).isSolidRender()
                    || !level.getBlockState(surface.above()).isAir())continue;
            if(plant)level.setBlock(surface,Blocks.AIR.defaultBlockState(),2);
            // Carve a deeper 2-3 block highland river channel when solid substrate supports it below.
            level.setBlock(pos,Blocks.WATER.defaultBlockState(),2);
            level.getChunk(pos).markPosForPostProcessing(pos);
            for (int depthStep = 1; depthStep <= 2; depthStep++) {
                var deeper = pos.below(depthStep);
                var under = deeper.below();
                if (!level.isInsideBuildHeight(under.getY())) break;
                var deeperState = level.getBlockState(deeper);
                if (!level.getBlockState(under).isSolidRender()) break;
                if (WildWorldFeatureSupport.reserved(level, deeper, false)) break;
                boolean deeperNatural = WildWorldFeatureSupport.isGroundForRock(deeperState)
                        || deeperState.is(Blocks.CLAY) || deeperState.is(Blocks.BASALT)
                        || deeperState.is(Blocks.SMOOTH_BASALT);
                if (!deeperNatural) break;
                // Only deepen if all 4 horizontal neighbors are solid or water so water never leaks out of hillsides
                boolean enclosed = true;
                for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var side = level.getBlockState(deeper.relative(dir));
                    if (!side.isSolidRender() && !side.is(Blocks.WATER)) {
                        enclosed = false;
                        break;
                    }
                }
                if (!enclosed) break;
                level.setBlock(deeper, Blocks.WATER.defaultBlockState(), 2);
            }
            changed=true;
        }
        return changed;
    }
}
