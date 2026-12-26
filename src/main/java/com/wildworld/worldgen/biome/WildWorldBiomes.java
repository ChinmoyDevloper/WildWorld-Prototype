package com.wildworld.worldgen.biome;

import com.wildworld.WildWorldMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * Defines all WildWorld biome keys (Phase B core 10 + Phase D expanded 8 = 18 biomes)
 * and registers WildWorldBiomeSource.
 */
public final class WildWorldBiomes {
    // Phase B core biomes
    public static final ResourceKey<Biome> ALPINE_GLACIER_MOUNTAINS = key("alpine_glacier_mountains");
    public static final ResourceKey<Biome> ARCTIC_FJORDS = key("arctic_fjords");
    public static final ResourceKey<Biome> REDWOOD_FOREST = key("redwood_forest");
    public static final ResourceKey<Biome> GOLDEN_CONIFER_HIGHLANDS = key("golden_conifer_highlands");
    public static final ResourceKey<Biome> RED_CANYONLANDS = key("red_canyonlands");
    public static final ResourceKey<Biome> LUSH_RIVER_VALLEY = key("lush_river_valley");
    public static final ResourceKey<Biome> TEMPERATE_PLAINS_HILLS = key("temperate_plains_hills");
    public static final ResourceKey<Biome> FOREST_ARCHIPELAGO = key("forest_archipelago");
    public static final ResourceKey<Biome> DEEP_WILD_OCEAN = key("deep_wild_ocean");
    public static final ResourceKey<Biome> FROZEN_WILD_OCEAN = key("frozen_wild_ocean");

    // Phase D expanded biomes
    public static final ResourceKey<Biome> AUTUMN_FOREST = key("autumn_forest");
    public static final ResourceKey<Biome> TROPICAL_ARCHIPELAGO = key("tropical_archipelago");
    public static final ResourceKey<Biome> BLOSSOM_MEADOW = key("blossom_meadow");
    public static final ResourceKey<Biome> WETLAND_MARSH = key("wetland_marsh");
    public static final ResourceKey<Biome> VOLCANIC_BARRENS = key("volcanic_barrens");
    public static final ResourceKey<Biome> CHARRED_WOODLANDS = key("charred_woodlands");
    public static final ResourceKey<Biome> CHALK_CLIFFS = key("chalk_cliffs");
    public static final ResourceKey<Biome> DRY_STEPPE = key("dry_steppe");
    public static final ResourceKey<Biome> HIMALAYAN_VALLEY = key("himalayan_valley");

    public static final List<ResourceKey<Biome>> ALL_BIOMES = List.of(
            ALPINE_GLACIER_MOUNTAINS,
            ARCTIC_FJORDS,
            REDWOOD_FOREST,
            GOLDEN_CONIFER_HIGHLANDS,
            RED_CANYONLANDS,
            LUSH_RIVER_VALLEY,
            TEMPERATE_PLAINS_HILLS,
            FOREST_ARCHIPELAGO,
            DEEP_WILD_OCEAN,
            FROZEN_WILD_OCEAN,
            AUTUMN_FOREST,
            TROPICAL_ARCHIPELAGO,
            BLOSSOM_MEADOW,
            WETLAND_MARSH,
            VOLCANIC_BARRENS,
            CHARRED_WOODLANDS,
            CHALK_CLIFFS,
            DRY_STEPPE,
            HIMALAYAN_VALLEY
    );

    private WildWorldBiomes() {
    }

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, name));
    }

    public static void register() {
        Registry.register(
                BuiltInRegistries.BIOME_SOURCE,
                Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, "wildworld_biomes"),
                WildWorldBiomeSource.CODEC
        );
    }
}
