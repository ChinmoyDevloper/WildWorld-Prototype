package com.wildworld;

import com.wildworld.core.WildWorldBorder;
import com.wildworld.worldgen.WildWorldDensityFunctions;
import com.wildworld.worldgen.biome.WildWorldBiomes;
import com.wildworld.worldgen.feature.WildWorldFeatures;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Main entry point for the WildWorld Fabric mod. */
public final class WildWorldMod implements ModInitializer {
    public static final String MOD_ID = "wildworld";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        WildWorldDensityFunctions.register();
        WildWorldBiomes.register();
        WildWorldFeatures.register();
        com.wildworld.worldgen.village.Settlement.register();
        WildWorldBorder.register();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(
                server -> com.wildworld.worldgen.terrain.WildWorldTerrain.clearCache());
        com.wildworld.core.CoastalNames.register();
        com.wildworld.core.EverestColdSystem.register();
        com.wildworld.core.BlizzardSystem.register();
        com.wildworld.core.WildWorldCreativeTab.register();
        LOGGER.info("WildWorld initialized (Phase A terrain + Phase B biomes + Phase C trees & rocks + Everest cold survival + 20,000x20,000 world border).");
    }
}
