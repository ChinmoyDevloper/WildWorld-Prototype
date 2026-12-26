package com.wildworld.worldgen.biome;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildworld.worldgen.noise.WildWorldNoise;
import com.wildworld.worldgen.terrain.ChalkBay;
import com.wildworld.worldgen.terrain.EverestRegion;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

import java.util.stream.Stream;

/**
 * Custom 26.4.1 BiomeSource for WildWorld (18 curated biomes).
 * Converts quart coordinates to block coordinates, reads Phase A terrain & climate channels
 * from Climate.Sampler (seed-isolated per RandomState), applies subtle domain-warped boundary
 * jitter, and selects biomes in deterministic priority order.
 */
public final class WildWorldBiomeSource extends BiomeSource {
    public static final MapCodec<WildWorldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    RegistryOps.retrieveGetter(Registries.BIOME)
            ).apply(instance, WildWorldBiomeSource::new)
    );

    private final Holder<Biome> alpineGlacierMountains;
    private final Holder<Biome> arcticFjords;
    private final Holder<Biome> redwoodForest;
    private final Holder<Biome> goldenConiferHighlands;
    private final Holder<Biome> redCanyonlands;
    private final Holder<Biome> lushRiverValley;
    private final Holder<Biome> temperatePlainsHills;
    private final Holder<Biome> forestArchipelago;
    private final Holder<Biome> deepWildOcean;
    private final Holder<Biome> frozenWildOcean;

    private final Holder<Biome> autumnForest;
    private final Holder<Biome> tropicalArchipelago;
    private final Holder<Biome> blossomMeadow;
    private final Holder<Biome> wetlandMarsh;
    private final Holder<Biome> volcanicBarrens;
    private final Holder<Biome> charredWoodlands;
    private final Holder<Biome> chalkCliffs;
    private final Holder<Biome> drySteppe;
    private final Holder<Biome> himalayanValley;

    public WildWorldBiomeSource(HolderGetter<Biome> biomes) {
        this.alpineGlacierMountains = biomes.getOrThrow(WildWorldBiomes.ALPINE_GLACIER_MOUNTAINS);
        this.arcticFjords = biomes.getOrThrow(WildWorldBiomes.ARCTIC_FJORDS);
        this.redwoodForest = biomes.getOrThrow(WildWorldBiomes.REDWOOD_FOREST);
        this.goldenConiferHighlands = biomes.getOrThrow(WildWorldBiomes.GOLDEN_CONIFER_HIGHLANDS);
        this.redCanyonlands = biomes.getOrThrow(WildWorldBiomes.RED_CANYONLANDS);
        this.lushRiverValley = biomes.getOrThrow(WildWorldBiomes.LUSH_RIVER_VALLEY);
        this.temperatePlainsHills = biomes.getOrThrow(WildWorldBiomes.TEMPERATE_PLAINS_HILLS);
        this.forestArchipelago = biomes.getOrThrow(WildWorldBiomes.FOREST_ARCHIPELAGO);
        this.deepWildOcean = biomes.getOrThrow(WildWorldBiomes.DEEP_WILD_OCEAN);
        this.frozenWildOcean = biomes.getOrThrow(WildWorldBiomes.FROZEN_WILD_OCEAN);

        this.autumnForest = biomes.getOrThrow(WildWorldBiomes.AUTUMN_FOREST);
        this.tropicalArchipelago = biomes.getOrThrow(WildWorldBiomes.TROPICAL_ARCHIPELAGO);
        this.blossomMeadow = biomes.getOrThrow(WildWorldBiomes.BLOSSOM_MEADOW);
        this.wetlandMarsh = biomes.getOrThrow(WildWorldBiomes.WETLAND_MARSH);
        this.volcanicBarrens = biomes.getOrThrow(WildWorldBiomes.VOLCANIC_BARRENS);
        this.charredWoodlands = biomes.getOrThrow(WildWorldBiomes.CHARRED_WOODLANDS);
        this.chalkCliffs = biomes.getOrThrow(WildWorldBiomes.CHALK_CLIFFS);
        this.drySteppe = biomes.getOrThrow(WildWorldBiomes.DRY_STEPPE);
        this.himalayanValley = biomes.getOrThrow(WildWorldBiomes.HIMALAYAN_VALLEY);
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(
                alpineGlacierMountains,
                arcticFjords,
                redwoodForest,
                goldenConiferHighlands,
                redCanyonlands,
                lushRiverValley,
                temperatePlainsHills,
                forestArchipelago,
                deepWildOcean,
                frozenWildOcean,
                autumnForest,
                tropicalArchipelago,
                blossomMeadow,
                wetlandMarsh,
                volcanicBarrens,
                charredWoodlands,
                chalkCliffs,
                drySteppe,
                himalayanValley
        );
    }

    @Override
    public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
        return (quartX, quartY, quartZ) -> resolveBiome(sampler, quartX, quartY, quartZ);
    }

    private Holder<Biome> resolveBiome(Climate.Sampler sampler, int quartX, int quartY, int quartZ) {
        // Quart-to-block conversion (center of 4x4x4 biome cell)
        int blockX = (quartX << 2) + 2;
        int blockY = (quartY << 2) + 2;
        int blockZ = (quartZ << 2) + 2;

        // Seed-isolated Phase A terrain & climate channels
        double continent = sampler.continentalness().sampleValue(blockX, 0, blockZ);
        double depth = sampler.depth().sampleValue(blockX, blockY, blockZ);
        double surfaceY = blockY + depth * 128.0;

        if (ChalkBay.weight(blockX, blockZ) >= 0.75) {
            if (surfaceY < 58) return deepWildOcean;
            if (blockZ < ChalkBay.Z - (Math.abs(blockX - ChalkBay.ISLES_X) < 500 ? 515 : 370) && surfaceY > 115) return temperatePlainsHills;
            return chalkCliffs;
        }

        double temp = sampler.temperature().sampleValue(blockX, 0, blockZ);
        double humidity = sampler.humidity().sampleValue(blockX, 0, blockZ);
        double weird = sampler.weirdness().sampleValue(blockX, 0, blockZ);

        // Domain-warped organic jitter so biome borders curve naturally
        double jitter = WildWorldNoise.noise2D(7717L, blockX * 0.012, blockZ * 0.012) * 0.06;
        double elev = surfaceY + jitter * 85.0;
        double t = temp + jitter;
        double h = humidity - jitter * 0.8;
        double w = weird + jitter * 0.5;

        // Single large dedicated Northern Everest Mountain & Snow Valley region on one side of the map
        double everestW = EverestRegion.weight(blockX, blockZ);
        if (everestW >= 0.35 && continent >= -0.10) {
            return himalayanValley;
        }

        // 1. Open Oceans (zero scattered frozen oceans outside the Everest region)
        if (continent < -0.14 || (surfaceY < 48.0 && continent < 0.08)) {
            return deepWildOcean;
        }

        // Conifer foothill transition belt bordering the Northern Everest massif
        if (everestW >= 0.12) {
            return redwoodForest;
        }

        // 4. Volcanic Barrens (rare high, warm-dry rugged highlands)
        if (elev >= 125.0 && t >= 0.18 && h < -0.18 && w > 0.35) {
            return volcanicBarrens;
        }

        // 5. Red Canyonlands (warm, dry highlands & mesas)
        if (elev >= 68.0 && t > 0.22 && h < -0.04) {
            return redCanyonlands;
        }

        // 6. Chalk Cliffs (rare pale coastal or mid-highland escarpments)
        if (continent < 0.16 && elev >= 74.0 && t >= -0.20 && t <= 0.25
                && (w < -0.45 || (continent < 0.045 && surfaceY >= 78.0))) {
            return chalkCliffs;
        }

        // 7. Give humid lowlands at or above sea level priority over coastal islands.
        if (continent >= 0.0 && surfaceY >= 63.0 && elev <= 69.0 && h > 0.28 && t > -0.10) {
            return wetlandMarsh;
        }

        // 8. Tropical & Forest Archipelagos (coastal islands & shores)
        if (continent < 0.08) {
            return (t > 0.22 && h > 0.05) ? tropicalArchipelago : forestArchipelago;
        }

        // 9. Lush River Valleys (humid lowlands, river corridors & lakes)
        if (elev <= 82.0 && h > 0.14) {
            return lushRiverValley;
        }

        // 10. Charred Woodlands (rare dry scorched forest pockets preparing for Phase G)
        if (t > 0.16 && h >= -0.24 && h <= -0.06 && w > 0.42) {
            return charredWoodlands;
        }

        // 11. Dry Steppe (warm-dry transition grasslands toward Red Canyonlands)
        if (t > 0.12 && h < -0.04) {
            return drySteppe;
        }

        // 12. Blossom Meadow (mild, scenic floral groves)
        if (elev >= 76.0 && elev <= 122.0 && t >= -0.05 && t <= 0.25 && w > 0.28 && h >= -0.12 && h <= 0.22) {
            return blossomMeadow;
        }

        // 13. Golden Conifer Highlands (cool-temperate rolling hills & meadows)
        if (elev >= 92.0 && h >= -0.25 && h <= 0.26) {
            return goldenConiferHighlands;
        }

        // 14. Autumn Forest (temperate seasonal amber forests)
        if (t >= -0.05 && t <= 0.26 && h >= 0.04 && h <= 0.26) {
            return autumnForest;
        }

        // 15. Redwood Forests (cool-humid slopes & foothills)
        if (elev >= 72.0 && h > 0.24 && t < 0.32) {
            return redwoodForest;
        }

        // 16. Temperate Plains & Hills (default mild land)
        return temperatePlainsHills;
    }

    public static ResourceKey<Biome> keyOf(Holder<Biome> holder) {
        return holder.unwrapKey().orElse(WildWorldBiomes.TEMPERATE_PLAINS_HILLS);
    }
}
