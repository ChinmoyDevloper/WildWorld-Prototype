package com.wildworld.core;

import com.wildworld.worldgen.biome.WildWorldBiomeSource;
import com.wildworld.worldgen.terrain.ChalkBay;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.WeakHashMap;

public final class CoastalNames {
    private CoastalNames() {}

    public static void register() {
        Map<ServerPlayer, String> previous = new WeakHashMap<>();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 != 0) return;
            var world = server.overworld();
            if (!(world.getChunkSource().getGenerator().getBiomeSource() instanceof WildWorldBiomeSource)) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                String name = player.level() == world ? ChalkBay.placeName(player.getX(), player.getZ()) : null;
                if (name == null) previous.remove(player);
                else if (!name.equals(previous.put(player, name))) player.sendOverlayMessage(Component.literal(name));
            }
        });
    }
}
