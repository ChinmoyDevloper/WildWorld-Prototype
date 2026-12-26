package com.wildworld.core;

import com.wildworld.worldgen.biome.WildWorldBiomes;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.biome.Biome;

/** Local snow squalls. No world weather writes, block edits or additional freeze damage. */
public final class BlizzardSystem {
    private BlizzardSystem() {}

    public static boolean exposed(net.minecraft.world.entity.player.Player player) {
        var level = player.level();
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD || !player.isAlive()
                || player.isSpectator() || player.isUnderWater()) return false;
        BlockPos pos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        var biome = level.getBiome(pos);
        return (biome.is(WildWorldBiomes.HIMALAYAN_VALLEY)
                || biome.is(WildWorldBiomes.ALPINE_GLACIER_MOUNTAINS)
                || biome.is(WildWorldBiomes.ARCTIC_FJORDS)
                || biome.is(WildWorldBiomes.FROZEN_WILD_OCEAN))
                && level.precipitationAt(pos) == Biome.Precipitation.SNOW;
    }

    // Only clients advertising this channel receive the storm clock. Vanilla
    // connections (including Geyser) continue to receive ordinary weather packets.
    public record StormPulse(long time) implements CustomPacketPayload {
        public static final Type<StormPulse> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("wildworld", "storm_pulse"));
        @Override public Type<StormPulse> type() { return TYPE; }
    }

    public static double gust(double ticks) {
        return 0.5 + 0.27 * Math.sin(ticks * 0.031) + 0.15 * Math.sin(ticks * 0.083)
                + 0.08 * Math.sin(ticks * 0.174);
    }

    // Integral of 0.48 + 1.12 * gust. Adjacent frames stay continuous even
    // when a gust dies down. Distances are blocks and the clock is game ticks.
    public static double travel(double t) {
        return 1.04 * t - 1.12 * (0.27 / 0.031 * Math.cos(t * 0.031)
                + 0.15 / 0.083 * Math.cos(t * 0.083) + 0.08 / 0.174 * Math.cos(t * 0.174));
    }

    public static double direction(double ticks) {
        return ticks * 0.002 + 0.08 * Math.sin(ticks * 0.021);
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(StormPulse.TYPE,
                StreamCodec.composite(ByteBufCodecs.VAR_LONG, StormPulse::time, StormPulse::new));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var level = server.overworld();
            long time = level.getGameTime();
            if (time % 4 != 0 || !level.isRaining()) return;

            boolean thunder = level.isThundering();
            // Shared wind direction and waxing/waning gusts for nearby players.
            double angle = direction(time);
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double gust = gust(time);
            int count = thunder ? 38 + (int)(24 * gust) : 20 + (int)(16 * gust);
            for (var player : level.players()) {
                if (!exposed(player)) continue;

                if (thunder && ServerPlayNetworking.canSend(player, StormPulse.TYPE)) {
                    if (time % 12 == 0) ServerPlayNetworking.send(player, new StormPulse(time));
                    continue;
                }

                double x = player.getX(), y = player.getEyeY(), z = player.getZ();
                // Only send to this player, so a crowd cannot multiply the effect.
                level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, false,
                        x - (thunder ? 4 * dx : 0), y + 1.3, z - (thunder ? 4 * dz : 0), count, 4.0, 2.0, 4.0, thunder ? 0.16 : 0.08);
                double sweep = thunder ? travel(time) % 10 - 5 : (time % 32) / 4.0 - 3.5;
                level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, false,
                        x + sweep * dx, y - (thunder ? 1.25 : 0.4), z + sweep * dz, count / 2, 2.1, 0.65, 2.1, thunder ? 0.22 : 0.09);
                if (thunder) {
                    // Count zero sends one particle with a directed velocity, including
                    // to clients that cannot render the custom Java weather pass.
                    for (int i = 0; i < 4; i++) {
                        double lane = (i - 1.5) * 1.35 + Math.sin(time * 0.17);
                        level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, false,
                                x - 4 * dx - lane * dz, y + Math.cos(i + time * 0.09), z - 4 * dz + lane * dx,
                                0, dx, -0.08, dz, 0.8 + 0.6 * gust);
                    }
                }
                if (time % (thunder ? 80 : 140) == 0) {
                    player.connection.send(new ClientboundSoundPacket(
                            BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ELYTRA_FLYING),
                            SoundSource.WEATHER, x - dx, y, z - dz, thunder ? 0.57f + (float)gust * 0.47f : 0.32f,
                            0.75f + (float)gust * 0.2f, time));
                }
            }
        });
    }
}

