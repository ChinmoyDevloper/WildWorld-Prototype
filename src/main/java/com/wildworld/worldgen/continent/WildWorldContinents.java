package com.wildworld.worldgen.continent;

import com.wildworld.worldgen.noise.WildWorldNoise;

/**
 * Generates the macro continentalness field in [-1.0, +1.0] for WildWorld:
 * large continents, deep ocean basins, inland seas/lakes, coastal archipelagos,
 * and a smooth ocean taper near the 20,000 x 20,000 (-10,000 to +10,000) boundary.
 */
public final class WildWorldContinents {
    public static final double WORLD_HALF_SIZE = 10_000.0;
    private static final double EDGE_TAPER_START = 8_700.0;

    private final long continentSeed;
    private final long warpXSeed;
    private final long warpZSeed;
    private final long islandSeed;
    private final long lakeBasinSeed;

    public WildWorldContinents(long worldSeed) {
        this.continentSeed = WildWorldNoise.mixSeed(worldSeed, 101L);
        this.warpXSeed = WildWorldNoise.mixSeed(worldSeed, 202L);
        this.warpZSeed = WildWorldNoise.mixSeed(worldSeed, 303L);
        this.islandSeed = WildWorldNoise.mixSeed(worldSeed, 404L);
        this.lakeBasinSeed = WildWorldNoise.mixSeed(worldSeed, 505L);
    }

    /**
     * Evaluates continentalness in [-1.0, +1.0].
     * Values < -0.10 are ocean/sea; -0.10..+0.08 are coasts; > +0.08 are continental interiors.
     */
    public double sampleContinent(double x, double z) {
        // Domain warp for natural curved coastlines and bays
        double wx = x + WildWorldNoise.fbm2D(warpXSeed, x * 0.00045, z * 0.00045, 3, 2.0, 0.5) * 650.0;
        double wz = z + WildWorldNoise.fbm2D(warpZSeed, x * 0.00045, z * 0.00045, 3, 2.0, 0.5) * 650.0;

        // Macro continents (~2800-3500 block scale)
        double macro = WildWorldNoise.fbm2D(continentSeed, wx * 0.00034, wz * 0.00034, 4, 2.0, 0.5);
        // Bias slightly toward land near the center of the playable world so spawn has rich continents
        double centerDist = Math.hypot(x, z);
        double centerBias = (1.0 - WildWorldNoise.smoothstep(500.0, 4_500.0, centerDist)) * 0.18;

        // Medium archipelago / coastal island variation
        double islands = WildWorldNoise.fbm2D(islandSeed, wx * 0.0014, wz * 0.0014, 3, 2.0, 0.5) * 0.22;

        // Inland sea / large lake depression inside continents
        double lakeRaw = WildWorldNoise.fbm2D(lakeBasinSeed, wx * 0.00085, wz * 0.00085, 2, 2.0, 0.5);
        double inlandSeaDip = lakeRaw > 0.36 ? -WildWorldNoise.smoothstep(0.36, 0.62, lakeRaw) * 0.45 : 0.0;

        double c = macro + centerBias + islands + inlandSeaDip;

        // Lift the single Northern Everest landmass naturally before applying the world-edge ocean taper
        c = com.wildworld.worldgen.terrain.EverestRegion.liftContinent(x, z, c);

        // Smoothly taper to deep ocean near the +-10,000 playable boundary
        double edgeDist = Math.max(Math.abs(x), Math.abs(z));
        if (edgeDist > EDGE_TAPER_START) {
            double t = WildWorldNoise.smoothstep(EDGE_TAPER_START, WORLD_HALF_SIZE, edgeDist);
            c = WildWorldNoise.lerp(c, -0.85, t);
        }

        return WildWorldNoise.clamp(c, -1.0, 1.0);
    }

    /** Returns [0.0, 1.0] strength for designated inland lake basins on land. */
    public double sampleLakeBasinMask(double x, double z) {
        double wx = x + WildWorldNoise.noise2D(warpXSeed, x * 0.0012, z * 0.0012) * 180.0;
        double wz = z + WildWorldNoise.noise2D(warpZSeed, x * 0.0012, z * 0.0012) * 180.0;
        double n = WildWorldNoise.fbm2D(lakeBasinSeed + 77L, wx * 0.0016, wz * 0.0016, 2, 2.0, 0.5);
        return WildWorldNoise.smoothstep(0.32, 0.56, n);
    }
}
