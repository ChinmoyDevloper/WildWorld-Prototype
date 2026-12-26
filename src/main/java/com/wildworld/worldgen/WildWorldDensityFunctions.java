package com.wildworld.worldgen;

import com.mojang.serialization.MapCodec;
import com.wildworld.WildWorldMod;
import com.wildworld.worldgen.terrain.WildWorldTerrain;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/**
 * Registers WildWorld's custom 26.4.1 DensityFunction codecs into BuiltInRegistries.DENSITY_FUNCTION_TYPE.
 */
public final class WildWorldDensityFunctions {
    private static final Identifier SEED_ANCHOR =
            Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, "world_seed_anchor");

    private enum Mode {
        CHANNEL_FLOOR(Interval.of(-1,1), DensityFunction.ALL_AXES),
        CHANNEL(Interval.of(0,320), DensityFunction.AXIS_X | DensityFunction.AXIS_Z),
        CONTINENTS(Interval.of(-1.0f, 1.0f), DensityFunction.AXIS_X | DensityFunction.AXIS_Z),
        TERRAIN_DEPTH(Interval.of(-4.0f, 4.0f), DensityFunction.ALL_AXES),
        TERRAIN_DENSITY(Interval.of(-16.0f, 16.0f), DensityFunction.ALL_AXES),
        SURFACE_HEIGHT(Interval.of(-64.0f, 320.0f), DensityFunction.AXIS_X | DensityFunction.AXIS_Z);

        final Interval range;
        final int domainAxes;

        Mode(Interval range, int domainAxes) {
            this.range = range;
            this.domainAxes = domainAxes;
        }
    }

    private static final class WildWorldDensityFunction implements DensityFunction {
        private final Mode mode;
        private final MapCodec<WildWorldDensityFunction> codec;

        WildWorldDensityFunction(Mode mode) {
            this.mode = mode;
            this.codec = MapCodec.unit(this);
        }

        @Override
        public DensitySampler compileSampler(CompileContext context) {
            long seed = context.createRandom(SEED_ANCHOR).nextLong();
            WildWorldTerrain terrain = WildWorldTerrain.forSeed(seed);
            return new DensitySampler() {
                @Override
                public void sampleVolume(SamplerContext ctx, DensityBuffer buffer, DensityVolume volume) {
                    DensitySampler.sampleVolumeNaive(ctx, buffer, volume, this);
                }

                @Override
                public float sampleValue(SamplerContext ctx, int x, int y, int z) {
                    return switch (mode) {
                        case CHANNEL_FLOOR -> {
                            if(y<48 || y>293)yield -1;
                            double bed=terrain.channelHeight(x,z);
                            if(bed==0 || y>bed || y<bed-12)yield -1;
                            // Preserve a shallow substrate through surface cave cuts only.
                            double depth=Math.min(bed,terrain.sampleSurfaceHeight(x,z))-y;
                            yield depth>=0 && depth<9 ? 0.12f : -1;
                        }
                        case CHANNEL -> (float) terrain.channelHeight(x,z);
                        case CONTINENTS -> (float) terrain.sampleContinent(x, z);
                        case TERRAIN_DEPTH -> (float) ((terrain.sampleSurfaceHeight(x, z) - y) / 128.0);
                        case TERRAIN_DENSITY -> (float) ((terrain.sampleSurfaceHeight(x, z) - y) / 24.0);
                        case SURFACE_HEIGHT -> (float) terrain.sampleSurfaceHeight(x, z);
                    };
                }
            };
        }

        @Override
        public DensityFunction rewriteChildren(DfRewriteRule rule) {
            return this;
        }

        @Override
        public Interval range() {
            return mode.range;
        }

        @Override
        public int domainAxes() {
            return mode.domainAxes;
        }

        @Override
        public MapCodec<? extends DensityFunction> codec() {
            return codec;
        }
    }

    private static final WildWorldDensityFunction CONTINENTS = new WildWorldDensityFunction(Mode.CONTINENTS);
    private static final WildWorldDensityFunction TERRAIN_DEPTH = new WildWorldDensityFunction(Mode.TERRAIN_DEPTH);
    private static final WildWorldDensityFunction TERRAIN_DENSITY = new WildWorldDensityFunction(Mode.TERRAIN_DENSITY);
    private static final WildWorldDensityFunction SURFACE_HEIGHT = new WildWorldDensityFunction(Mode.SURFACE_HEIGHT);

    private static final WildWorldDensityFunction CHANNEL = new WildWorldDensityFunction(Mode.CHANNEL);
    public static DensitySampler channel(net.minecraft.world.level.levelgen.RandomState state) {
        return state.getSampler(CHANNEL);
    }

    private WildWorldDensityFunctions() {
    }

    public static void register() {
        register("channel_floor", new WildWorldDensityFunction(Mode.CHANNEL_FLOOR));
        register("continents", CONTINENTS);
        register("terrain_depth", TERRAIN_DEPTH);
        register("terrain_density", TERRAIN_DENSITY);
        register("surface_height", SURFACE_HEIGHT);
    }

    private static void register(String name, WildWorldDensityFunction fn) {
        Registry.register(
                BuiltInRegistries.DENSITY_FUNCTION_TYPE,
                Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, name),
                fn.codec()
        );
    }
}
