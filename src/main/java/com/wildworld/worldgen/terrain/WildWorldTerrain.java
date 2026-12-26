package com.wildworld.worldgen.terrain;

import com.wildworld.worldgen.continent.WildWorldContinents;
import com.wildworld.worldgen.noise.WildWorldNoise;

import java.util.LinkedHashMap;

/**
 * Core procedural terrain engine for WildWorld Phase A.
 * Combines continental basins, smooth rolling hills, valleys, terraced canyon mesas,
 * ridged alpine mountain ranges, and the Priority-Flood drainage network.
 * Thread-safe via immutable per-seed state and a ThreadLocal column cache.
 */
public final class WildWorldTerrain {
    private static final LinkedHashMap<Long, WildWorldTerrain> INSTANCES = new LinkedHashMap<>(4, .75f, true);
    private final long seed;
    private static final int CACHE_SIZE = 1024;
    private static final int CACHE_MASK = CACHE_SIZE - 1;

    private final WildWorldContinents continents;
    private final WildWorldDrainage drainage;

    private final long isletSeed;
    private final long bluffSeed;
    private final long hillSeed;
    private final long mountainSeed;
    private final long mountainMaskSeed;
    private final long mesaMaskSeed;
    private final long canyonSeed;
    private final long warpXSeed;
    private final long warpZSeed;

    private static final class ColumnCache {
        long owner;
        final long[] channelKeys = new long[CACHE_SIZE];
        final double[] channels = new double[CACHE_SIZE];
        final long[] keys = new long[CACHE_SIZE];
        final double[] heights = new double[CACHE_SIZE];
        final double[] conts = new double[CACHE_SIZE];

        ColumnCache() {
            java.util.Arrays.fill(keys, Long.MIN_VALUE);
            java.util.Arrays.fill(channelKeys, Long.MIN_VALUE);
        }
    }

    private static final ThreadLocal<ColumnCache> threadCache = ThreadLocal.withInitial(ColumnCache::new);

    private WildWorldTerrain(long worldSeed) {
        this.seed = worldSeed;
        this.continents = new WildWorldContinents(worldSeed);
        this.isletSeed = WildWorldNoise.mixSeed(worldSeed, 1608L);
        this.bluffSeed = WildWorldNoise.mixSeed(worldSeed, 1609L);
        this.hillSeed = WildWorldNoise.mixSeed(worldSeed, 1101L);
        this.mountainSeed = WildWorldNoise.mixSeed(worldSeed, 1202L);
        this.mountainMaskSeed = WildWorldNoise.mixSeed(worldSeed, 1303L);
        this.mesaMaskSeed = WildWorldNoise.mixSeed(worldSeed, 1404L);
        this.canyonSeed = WildWorldNoise.mixSeed(worldSeed, 1505L);
        this.warpXSeed = WildWorldNoise.mixSeed(worldSeed, 1606L);
        this.warpZSeed = WildWorldNoise.mixSeed(worldSeed, 1707L);

        this.drainage = WildWorldDrainage.build(worldSeed, new WildWorldDrainage.BaseHeightSampler() {
            @Override
            public double sampleBaseHeight(double x, double z) {
                return computeMacroHeight(x, z);
            }

            @Override
            public boolean isDesignatedLakeSink(double x, double z, double baseHeight) {
                return baseHeight > 63.0 && baseHeight < 80.0 && continents.sampleLakeBasinMask(x, z) > 0.62;
            }
        });
    }

    // Called when binding density samplers, never in the column hot path.
    public static synchronized WildWorldTerrain forSeed(long worldSeed) {
        var terrain = INSTANCES.computeIfAbsent(worldSeed, WildWorldTerrain::new);
        if (INSTANCES.size() > 2) INSTANCES.pollFirstEntry();
        return terrain;
    }

    public static synchronized void clearCache() {
        INSTANCES.clear();
        threadCache.remove();
    }

    static synchronized int cacheSize() { return INSTANCES.size(); }
    int uphillEdges() { return drainage.uphillEdges(); }

    private ColumnCache columns() {
        var cache = threadCache.get();
        if (cache.owner != seed) {
            java.util.Arrays.fill(cache.keys, Long.MIN_VALUE);
            java.util.Arrays.fill(cache.channelKeys, Long.MIN_VALUE);
            cache.owner = seed;
        }
        return cache;
    }

    public double channelHeight(int x,int z) {
        var cache=columns();
        long key=((long)x<<32) ^ (z&0xffffffffL);
        int slot=((x*73856093)^(z*19349663))&CACHE_MASK;
        if(cache.channelKeys[slot]!=key){
            cache.channelKeys[slot]=key;
            cache.channels[slot]=(ChalkBay.weight(x,z)>0 || EverestRegion.weight(x,z)>0.22) ? 0 : drainage.channelHeight(x,z);
        }
        return cache.channels[slot];
    }

    public double sampleContinent(int x, int z) {
        ColumnCache cache = columns();
        long key = (((long) x) << 32) ^ (z & 0xFFFFFFFFL);
        int slot = ((x * 73856093) ^ (z * 19349663)) & CACHE_MASK;
        if (cache.keys[slot] == key) {
            return cache.conts[slot];
        }
        double c = continents.sampleContinent(x, z);
        double h = computeFinalHeight(x, z, c);
        cache.keys[slot] = key;
        cache.conts[slot] = c;
        cache.heights[slot] = h;
        return c;
    }

    public double sampleSurfaceHeight(int x, int z) {
        ColumnCache cache = columns();
        long key = (((long) x) << 32) ^ (z & 0xFFFFFFFFL);
        int slot = ((x * 73856093) ^ (z * 19349663)) & CACHE_MASK;
        if (cache.keys[slot] == key) {
            return cache.heights[slot];
        }
        double c = continents.sampleContinent(x, z);
        double h = computeFinalHeight(x, z, c);
        cache.keys[slot] = key;
        cache.conts[slot] = c;
        cache.heights[slot] = h;
        return h;
    }

    private double computeFinalHeight(double x, double z, double c) {
        double base = computeMacroHeightWithContinent(x, z, c);
        double weight = ChalkBay.weight(x, z);
        if (weight == 1) return ChalkBay.height(x, z);
        // Suppress coarse drainage zig-zag trenches inside the frozen Everest snow valleys
        double everestW = EverestRegion.weight(x, z);
        double natural = everestW >= 0.30 ? base
                : everestW <= 0.12 ? drainage.applyRiverAndLakeCarve(x, z, base)
                : WildWorldNoise.lerp(drainage.applyRiverAndLakeCarve(x, z, base), base,
                        WildWorldNoise.smoothstep(0.12, 0.30, everestW));
        return weight == 0 ? natural : WildWorldNoise.lerp(natural, ChalkBay.height(x, z), weight);
    }

    private double computeMacroHeight(double x, double z) {
        return computeMacroHeightWithContinent(x, z, continents.sampleContinent(x, z));
    }

    private double computeMacroHeightWithContinent(double x, double z, double c) {
        double h;
        // 1. Ocean basins & coastal shelf
        if (c < -0.10) {
            double oceanT = WildWorldNoise.smoothstep(-0.75, -0.10, c);
            h = WildWorldNoise.lerp(20.0, 58.0, oceanT);
        } else {
            // Smooth coastal transition from ocean shelf (58) to inland lowlands (66..82)
            double landFactor = WildWorldNoise.smoothstep(-0.10, 0.22, c);
            double coastBase = WildWorldNoise.lerp(58.0, 74.0, landFactor);

            // Domain warp for organic landform curves
            double wx = x + WildWorldNoise.fbm2D(warpXSeed, x * 0.0008, z * 0.0008, 2, 2.0, 0.5) * 240.0;
            double wz = z + WildWorldNoise.fbm2D(warpZSeed, x * 0.0008, z * 0.0008, 2, 2.0, 0.5) * 240.0;

            // 2. Smooth rolling hills & broad valleys
            double hillNoise = WildWorldNoise.fbm2D(hillSeed, wx * 0.0018, wz * 0.0018, 4, 2.0, 0.48);
            double hills = (hillNoise * 0.5 + 0.5) * 44.0 * landFactor;

            // 3. Ridged alpine mountain ranges (dramatic snow-and-rock peaks inside -64..319)
            double rangeMaskRaw = WildWorldNoise.fbm2D(mountainMaskSeed, wx * 0.00055, wz * 0.00055, 3, 2.0, 0.5);
            double rangeMask = WildWorldNoise.smoothstep(0.06, 0.36, rangeMaskRaw)
                    * WildWorldNoise.smoothstep(-0.02, 0.22, c);
            double ridge = WildWorldNoise.ridged2D(mountainSeed, wx * 0.0012, wz * 0.0012, 5, 2.08, 0.54);
            double sharpPeak = WildWorldNoise.ridged2D(mountainSeed + 555L, wx * 0.0024, wz * 0.0024, 3, 2.1, 0.5);
            double alpineHeight = (Math.pow(ridge, 1.15) * 205.0 + Math.pow(sharpPeak, 2.2) * 80.0) * rangeMask;

            // 4. Flat-topped canyon mesas & stepped plateaus (isolated regional plateaus)
            double mesaMaskRaw = WildWorldNoise.fbm2D(mesaMaskSeed, wx * 0.00065, wz * 0.00065, 2, 2.0, 0.5);
            double mesaMask = WildWorldNoise.smoothstep(0.22, 0.48, mesaMaskRaw)
                    * (1.0 - rangeMask * 0.85)
                    * WildWorldNoise.smoothstep(0.04, 0.24, c);

            double mesaBase = 0.0;
            if (mesaMask > 0.001) {
                double plateauRaw = WildWorldNoise.fbm2D(canyonSeed, wx * 0.0016, wz * 0.0016, 3, 2.0, 0.5);
                // Terrace into 2 dramatic cliff steps with flat tops
                double stepped = WildWorldNoise.smoothstep(-0.15, -0.02, plateauRaw) * 48.0
                        + WildWorldNoise.smoothstep(0.18, 0.28, plateauRaw) * 42.0;
                // Carve winding canyon channels through the plateau
                double canyonLine = Math.abs(WildWorldNoise.fbm2D(canyonSeed + 99L, wx * 0.0022, wz * 0.0022, 2, 2.0, 0.5));
                double canyonCut = 1.0 - WildWorldNoise.smoothstep(0.04, 0.14, canyonLine);
                mesaBase = stepped * (1.0 - canyonCut * 0.88) * mesaMask;
            }

            h = coastBase + hills + alpineHeight + mesaBase;
            if (c < 0.15) {
                // Fade to the original shelf and interior at both edges of the coastal band.
                double coast = WildWorldNoise.smoothstep(-0.10, -0.065, c)
                        * (1.0 - WildWorldNoise.smoothstep(0.02, 0.15, c));
                double shore = WildWorldNoise.fbm2D(isletSeed, x * 0.012, z * 0.012, 3, 2.0, 0.5);
                h += coast * shore * 11.0;

                // Narrow headlands rise out of the same inlets, leaving ordinary beaches between them.
                double promontory = WildWorldNoise.noise2D(bluffSeed, wx * 0.003, wz * 0.003);
                double edge = c + shore * 0.048;
                double ledge = coast * WildWorldNoise.smoothstep(0.04, 0.32, promontory)
                        * WildWorldNoise.smoothstep(-0.056, -0.043, edge);
                double plateau = 96.0 + promontory * 14.0 + shore * 3.0;
                h += ledge * Math.max(0.0, plateau - h);
            }
        }
        // Apply the single dedicated Northern Everest Mountain & Snow Valley region cleanly across land & coast
        h = EverestRegion.apply(seed, x, z, h);
        return WildWorldNoise.clamp(h, 18.0, 296.0);
    }
}
