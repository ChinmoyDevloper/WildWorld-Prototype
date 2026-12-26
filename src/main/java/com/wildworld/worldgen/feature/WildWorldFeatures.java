package com.wildworld.worldgen.feature;

import com.wildworld.WildWorldMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Registers WildWorld Phase C custom Feature codecs into BuiltInRegistries.FEATURE_TYPE.
 */
public final class WildWorldFeatures {
    private WildWorldFeatures() {
    }

    public static void register() {
        register("channel", ChannelFeature.CODEC);
        register("chalk_bay", ChalkBayFeature.CODEC);
        register("grove_tree", GroveTreeFeature.CODEC);
        register("alpine_conifer", AlpineConiferFeature.CODEC);
        register("giant_redwood", GiantRedwoodFeature.CODEC);
        register("branching_birch", BranchingBirchFeature.CODEC);
        register("rock_cluster", RockClusterFeature.CODEC);
        register("fallen_log", FallenLogFeature.CODEC);
        register("autumn_canopy_tree", AutumnCanopyTreeFeature.CODEC);
        register("blossom_tree", BlossomTreeFeature.CODEC);
        register("white_spruce", WhiteSpruceFeature.CODEC);
    }

    private static void register(String name, com.mojang.serialization.MapCodec<? extends Feature> codec) {
        Registry.register(
                BuiltInRegistries.FEATURE_TYPE,
                Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, name),
                codec
        );
    }
}
