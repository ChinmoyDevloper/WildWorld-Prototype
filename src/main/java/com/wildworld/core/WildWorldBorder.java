package com.wildworld.core;

import com.wildworld.WildWorldMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/** Enforces the 20,000 x 20,000 (-10,000 to +10,000) playable world border on WildWorld worlds. */
public final class WildWorldBorder {
    public static final double WORLD_BORDER_SIZE = 20_000.0;
    public static final double WORLD_BORDER_CENTER_X = 0.0;
    public static final double WORLD_BORDER_CENTER_Z = 0.0;

    private static final ResourceKey<NoiseGeneratorSettings> WILDWORLD_OVERWORLD_SETTINGS =
            ResourceKey.create(
                    Registries.NOISE_SETTINGS,
                    Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, "wildworld_overworld")
            );

    private WildWorldBorder() {
    }

    public static void register() {
        ServerLevelEvents.LOAD.register((server, level) -> {
            if (!level.dimension().equals(Level.OVERWORLD)) {
                return;
            }
            if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator noiseGen)) {
                return;
            }
            if (!noiseGen.generatorSettings().is(WILDWORLD_OVERWORLD_SETTINGS)) {
                return;
            }

            WorldBorder border = level.getWorldBorder();
            if (border.getCenterX() != WORLD_BORDER_CENTER_X
                    || border.getCenterZ() != WORLD_BORDER_CENTER_Z
                    || border.getSize() != WORLD_BORDER_SIZE) {
                border.setCenter(WORLD_BORDER_CENTER_X, WORLD_BORDER_CENTER_Z);
                border.setSize(WORLD_BORDER_SIZE);
                WildWorldMod.LOGGER.info(
                        "Configured WildWorld overworld border: center=({}, {}), size={} (-10000 to +10000)",
                        WORLD_BORDER_CENTER_X,
                        WORLD_BORDER_CENTER_Z,
                        WORLD_BORDER_SIZE
                );
            }
        });
    }
}
