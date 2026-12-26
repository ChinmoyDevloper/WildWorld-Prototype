package com.wildworld.worldgen.terrain;

import com.wildworld.worldgen.noise.WildWorldNoise;

/**
 * Single large dedicated Northern Everest Mountain & Glacial Snow Valley region on one side of the map.
 * Centered on the North-Northeast continent (X = +2800, Z = -5600), spanning ~8,400 x 6,400 blocks
 * with broad smooth snow basins, sweeping natural valleys, and sharp dark-rock & snow peaks up to Y=296.
 * Smoothly raises its own landmass toward the coast so there are never sudden vertical ocean cliff walls.
 */
public final class EverestRegion {
    public static final double CENTER_X = 2_800.0;
    public static final double CENTER_Z = -5_600.0;
    public static final double RADIUS_X = 4_200.0;
    public static final double RADIUS_Z = 3_200.0;

    private EverestRegion() {
    }

    /**
     * Smooth domain-warped region weight in [0.0, 1.0].
     * >= 0.35: Core Everest snowy mountains & snow valleys (wildworld:himalayan_valley).
     * 0.12..0.35: Conifer forest foothill transition belt (wildworld:redwood_forest).
     * < 0.12: Outside the Everest region (zero snow).
     */
    public static double weight(double x, double z) {
        double wx = x + WildWorldNoise.fbm2D(91011L, x * 0.00042, z * 0.00042, 3, 2.0, 0.5) * 560.0;
        double wz = z + WildWorldNoise.fbm2D(92023L, x * 0.00042, z * 0.00042, 3, 2.0, 0.5) * 560.0;

        double nx = (wx - CENTER_X) / RADIUS_X;
        double nz = (wz - CENTER_Z) / RADIUS_Z;
        double dist = Math.hypot(nx, nz);
        if (dist >= 1.18) {
            return 0.0;
        }
        return 1.0 - WildWorldNoise.smoothstep(0.52, 1.18, dist);
    }

    /** Gently lifts continentalness inside the Everest landmass so it blends naturally with oceans. */
    public static double liftContinent(double x, double z, double naturalContinent) {
        double w = weight(x, z);
        if (w <= 0.0001) {
            return naturalContinent;
        }
        // Keep natural ocean edge taper near the +-10,000 world border
        double edgeDist = Math.max(Math.abs(x), Math.abs(z));
        if (edgeDist > 8_700.0) {
            double borderKeep = 1.0 - WildWorldNoise.smoothstep(8_700.0, 9_600.0, edgeDist);
            w *= borderKeep;
        }
        double targetContinent = WildWorldNoise.lerp(naturalContinent, 0.48, w * 0.85);
        return Math.max(naturalContinent, targetContinent);
    }

    /**
     * Shapes the large Northern Everest massif with smooth natural snow valleys and sharp
     * pyramidal dark-rock-and-snow peaks rising up to Y = 296 (Bedrock-compatible -64..319).
     */
    public static double apply(long worldSeed, double x, double z, double naturalHeight) {
        double w = weight(x, z);
        if (w <= 0.0001) {
            return naturalHeight;
        }

        // Respect the +-10,000 ocean world border smoothly
        double edgeDist = Math.max(Math.abs(x), Math.abs(z));
        if (edgeDist > 8_700.0) {
            w *= (1.0 - WildWorldNoise.smoothstep(8_700.0, 9_600.0, edgeDist));
        }
        if (w <= 0.0001) {
            return naturalHeight;
        }

        long peakSeed = WildWorldNoise.mixSeed(worldSeed, 55101L);
        long massifSeed = WildWorldNoise.mixSeed(worldSeed, 55207L);
        long warpSeed = WildWorldNoise.mixSeed(worldSeed, 55313L);

        double wx = x + WildWorldNoise.fbm2D(warpSeed, x * 0.00065, z * 0.00065, 3, 2.0, 0.5) * 320.0;
        double wz = z + WildWorldNoise.fbm2D(warpSeed + 71L, x * 0.00065, z * 0.00065, 3, 2.0, 0.5) * 320.0;

        // 1. Broad, smooth snow plains & wide natural glacial valleys (no artificial zig-zag lines)
        double basinRoll = WildWorldNoise.fbm2D(massifSeed, wx * 0.0009, wz * 0.0009, 3, 2.0, 0.5);
        double snowValleyFloor = 78.0 + (basinRoll * 0.5 + 0.5) * 26.0; // smooth rolling 78..104 snow basin

        // 2. Mountain range clusters separated by wide open snow valleys (matching the K2/Everest reference)
        double rangeClusterRaw = WildWorldNoise.fbm2D(massifSeed + 419L, wx * 0.00072, wz * 0.00072, 3, 2.0, 0.5);
        double rangeMask = WildWorldNoise.smoothstep(-0.04, 0.34, rangeClusterRaw);

        // 3. Sharp pyramidal Everest ridges & spires rising dramatically from the smooth snow basin
        double ridge = WildWorldNoise.ridged2D(peakSeed, wx * 0.00135, wz * 0.00135, 5, 2.08, 0.52);
        double spire = WildWorldNoise.ridged2D(peakSeed + 333L, wx * 0.0026, wz * 0.0026, 4, 2.12, 0.50);
        double foothills = Math.pow(ridge, 1.35) * 142.0;
        double sharpSummits = Math.pow(spire, 1.85) * 84.0;

        double everestHeight = snowValleyFloor + (foothills + sharpSummits) * rangeMask;

        // 4. Big frozen glacial lakes (shallow icy shores sloping down to deep basins below Y=63)
        double lakeNoise = WildWorldNoise.fbm2D(massifSeed + 811L, wx * 0.00105, wz * 0.00105, 3, 2.0, 0.5);
        double lakeMask = WildWorldNoise.smoothstep(0.16, 0.46, lakeNoise)
                * (1.0 - WildWorldNoise.smoothstep(0.12, 0.45, rangeMask));
        if (lakeMask > 0.001) {
            double depthVar = WildWorldNoise.fbm2D(massifSeed + 997L, wx * 0.0017, wz * 0.0017, 2, 2.0, 0.5) * 0.5 + 0.5;
            double deepCenter = WildWorldNoise.smoothstep(0.35, 0.85, lakeMask);
            double lakeBed = WildWorldNoise.lerp(60.5 - depthVar * 4.5, 42.0 + (1.0 - depthVar) * 8.0, deepCenter);
            everestHeight = WildWorldNoise.lerp(everestHeight, lakeBed, lakeMask);
        }

        // Smooth C2 blend with surrounding terrain (zero sudden vertical cliffs)
        double smoothW = w * w * (3.0 - 2.0 * w);
        double blended = WildWorldNoise.lerp(naturalHeight, everestHeight, smoothW);
        return WildWorldNoise.clamp(blended, 18.0, 296.0);
    }
}
