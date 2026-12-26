package com.wildworld.client;

import com.wildworld.core.BlizzardSystem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** One local envelope for blowing snow, visibility and weather audio. */
public final class BlizzardClient implements ClientModInitializer {
    private static ClientLevel world;
    private static long clockOffset;
    private static float previous, exposure;
    private static WindLoop wind;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BlizzardSystem.StormPulse.TYPE, (packet, context) -> {
            var level = context.client().level;
            if (level != null && world == level) {
                long difference = packet.time() - level.getGameTime();
                // Ignore normal latency jitter, resync if the world clock drifts.
                if (Math.abs(difference - clockOffset) > 6) clockOffset = difference;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(BlizzardClient::tick);
    }

    private static void tick(Minecraft client) {
        var level = client.level;
        if (level != world || client.player == null) {
            if (wind != null) client.getSoundManager().stop(wind);
            wind = null;
            world = level;
            clockOffset = 0;
            previous = exposure = 0;
        }
        if (level == null || client.player == null || client.isPaused()) return;
        boolean outside = level.isThundering() && BlizzardSystem.exposed(client.player);
        previous = exposure;
        exposure = outside ? Math.min(1, exposure + 0.065f) : Math.max(0, exposure - 0.16f);
        if (exposure > 0 && (wind == null || wind.isStopped()
                || (level.getGameTime() % 40 == 0 && !client.getSoundManager().isActive(wind)))) {
            wind = new WindLoop();
            client.getSoundManager().play(wind);
        }
    }

    public static float strength(ClientLevel level, float partial) {
        if (level != world) return 0;
        float x = previous + (exposure - previous) * partial;
        return x * x * (3 - 2 * x);
    }

    public static double time(ClientLevel level, float partial) {
        return level.getGameTime() + clockOffset + (double)partial;
    }

    private static final class WindLoop extends AbstractTickableSoundInstance {
        WindLoop() {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.02f;
            pitch = 0.68f;
        }

        @Override public void tick() {
            if (world == null || wind != this || exposure <= 0) {
                stop();
                return;
            }
            double t = time(world, 0);
            float gust = (float)BlizzardSystem.gust(t);
            volume = exposure * (0.26f + 0.62f * gust);
            pitch = 0.61f + 0.39f * gust + 0.025f * (float)Math.sin(t * 0.29);
        }
    }
}
