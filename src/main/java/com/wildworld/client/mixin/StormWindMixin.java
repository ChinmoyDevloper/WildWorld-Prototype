package com.wildworld.client.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildworld.core.BlizzardSystem;
import com.wildworld.client.BlizzardClient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class StormWindMixin {
    @Unique private volatile double wildworldTicks = -1;
    @Unique private volatile float wildworldPower;

    @Inject(method="extractRenderState", at=@At("TAIL"))
    private void wildworldExtract(ClientLevel level, float partial, Vec3 eye, WeatherRenderState state, CallbackInfo ci) {
        float power = BlizzardClient.strength(level, partial);
        if (power <= 0 || state.snowColumns.isEmpty()) {
            wildworldTicks = -1;
            return;
        }
        var type = Minecraft.getInstance().gameRenderer.mainCamera().getFogType();
        if (type != FogType.ATMOSPHERIC && type != FogType.NONE) {
            wildworldTicks = -1;
            return;
        }
        // Cap transparent overdraw independently of the client's render distance.
        var snow = state.snowColumns;
        if (snow.size() > 168) snow.subList(168, snow.size()).clear();
        wildworldPower = power;
        wildworldTicks = BlizzardClient.time(level, partial);
    }

    @Inject(method="prepareInstances", at=@At("HEAD"), cancellable=true)
    private void wildworldWind(VertexConsumer out, List<?> columns, Vec3 eye, float opacity,
                               int radius, float intensity, CallbackInfo ci) {
        double t = wildworldTicks;
        // Vanilla uses 1 for rain and 0.8 for snow. Keep exactly one quad per
        // snow column to respect the fixed vertex buffer and draw count.
        if (t < 0 || opacity != 0.8f || columns.isEmpty()) return;
        ci.cancel();
        double angle = BlizzardSystem.direction(t);
        double gust = BlizzardSystem.gust(t);
        double travel = BlizzardSystem.travel(t);
        float power = wildworldPower;
        for (int i = 0; i < columns.size(); i++) {
            // Independent radial and angular sequences avoid empty sectors.
            double phase = i * 2.39996323;
            double seed = (i * 0.41421356237 + 0.17) % 1;
            boolean drift = (i & 7) == 0;
            // A second, finer layer crosses the wind axis. With parallel sheets
            // only, looking upwind leaves a clear hole around the vanishing point.
            boolean fine = (i & 3) == 1;
            double wave = Math.sin(phase * 3 + t * 0.052);
            double course = angle + (fine ? 0.34 : 0.04 + 0.13 * seed) * wave;
            double dx = Math.cos(course), dz = Math.sin(course);
            double a = drift ? 0 : Math.cos(phase);
            double b = drift ? -1 : Math.sin(phase);
            double d = drift ? 1.08 + seed * 0.48 : 0.34 + 4.25 * seed + 0.09 * wave;
            if (fine) d = 0.21 + 1.85 * seed + 0.07 * wave;
            double fall = drift ? 0.025 * wave : 0.09 + 0.06 * wave + 0.1 * (1 - gust);
            double span = drift ? 2.9 : 2.25 + 1.35 * seed;
            double width = drift ? 1.9 : 0.65 + seed * 0.8;
            double rate = drift ? 0.011 : 0.013 + 0.014 * ((i * 0.3267) % 1);
            if (fine) rate *= 2.4;
            float u = (float)((i * 0.754877 + t * 0.009 + wave * 0.07) % 1);
            float v = (float)((i * 0.371 + travel * rate) % 1);
            int alpha = (int)((34 + 13 * gust + 5 * wave) * intensity * power);
            int color = (alpha << 24) | 0xf4faff;
            for (int corner = 0; corner < 4; corner++) {
                double along = corner < 2 ? -span : span;
                double side = corner == 0 || corner == 3 ? -width : width;
                double across = d * a - side * b;
                double y = d * b + side * a - along * fall;
                out.addVertex((float)(dx * along - dz * across), (float)y, (float)(dz * along + dx * across))
                        .setUv(u + (side > 0 ? (fine ? 9 : 5) : 0), (float)(along * rate) - v)
                        .setColor(color).setLight(0x00f000f0);
            }
        }
    }
}

