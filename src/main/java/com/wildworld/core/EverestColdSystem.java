package com.wildworld.core;

import com.wildworld.worldgen.biome.WildWorldBiomes;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;

/**
 * Server-side lethal cold system for wildworld:himalayan_valley.
 * Players in Survival/Adventure must wear the full 4-piece Everest Thermal Suit
 * (crafted from vanilla dyed leather + wool with wildworld_thermal custom_data)
 * or stay beside a heat source, otherwise they freeze to death.
 */
public final class EverestColdSystem {
    public static final String THERMAL_TAG = "wildworld_thermal";
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static int tickCounter = 0;

    private EverestColdSystem() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tickPlayer(player);
            }
        });
    }

    private static void tickPlayer(ServerPlayer player) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            return;
        }
        ServerLevel level = player.level();
        BlockPos pos = player.blockPosition();
        if (!level.getBiome(pos).is(WildWorldBiomes.HIMALAYAN_VALLEY)) {
            return;
        }

        int pieces = countThermalPieces(player);
        if (pieces >= 4 || isNearHeatSource(level, pos)) {
            if (player.getTicksFrozen() > 0) {
                player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 30));
            }
            return;
        }

        int missing = 4 - pieces;
        int nextFreeze = Math.min(200, player.getTicksFrozen() + missing * 24);
        player.setTicksFrozen(nextFreeze);

        player.sendSystemMessage(
                Component.literal("❄ Freezing cold! Wear a full Thermal Suit (" + pieces + "/4)"),
                true
        );

        if (nextFreeze >= player.getTicksRequiredToFreeze()) {
            float damage = 0.5f * missing; // 0.5 to 2.0 HP/sec depending on missing pieces
            player.hurtServer(level, level.damageSources().freeze(), damage);
        }
    }

    private static int countThermalPieces(ServerPlayer player) {
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            if (data != null && data.copyTag().getBooleanOr(THERMAL_TAG, false)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isNearHeatSource(ServerLevel level, BlockPos center) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    var state = level.getBlockState(center.offset(dx, dy, dz));
                    if (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                            || state.is(Blocks.FIRE) || state.is(Blocks.LAVA)
                            || state.is(Blocks.MAGMA_BLOCK)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
