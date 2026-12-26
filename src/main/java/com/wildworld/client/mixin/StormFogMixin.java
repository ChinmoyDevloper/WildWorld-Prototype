package com.wildworld.client.mixin;

import com.wildworld.core.BlizzardSystem;
import com.wildworld.client.BlizzardClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class StormFogMixin {
    @Inject(method="setupFog", at=@At("RETURN"))
    private void wildworldFog(Camera camera, int distance, DeltaTracker delta, float brightness,
            ClientLevel level, boolean thick, CallbackInfoReturnable<FogData> result) {
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float exposure = BlizzardClient.strength(level, partial);
        if (exposure <= 0) return;
        var type = camera.getFogType();
        if (type != FogType.ATMOSPHERIC && type != FogType.NONE) return;
        var fog = result.getReturnValue();
        if (fog == null || fog.shouldCreateBossFog || fog.environmentalEnd <= 6) return;
        double t = BlizzardClient.time(level, partial);
        double angle = BlizzardSystem.direction(t);
        var view = camera.forwardVector();
        double headwind = Math.max(0, -view.x() * Math.cos(angle) - view.z() * Math.sin(angle));
        double gust = BlizzardSystem.gust(t);
        // Lulls briefly reveal the trail. Looking into the wind during a surge
        // brings the whiteout closer, while the first block stays readable.
        float range = (float)(4.0 + 11 * Math.pow(1 - gust, 1.65) - 1.25 * headwind * gust);
        float end = range / exposure;
        fog.environmentalStart = 0.75f;
        fog.environmentalEnd = Math.min(fog.environmentalEnd, end);
        fog.skyEnd = Math.min(fog.skyEnd, end);
        fog.cloudEnd = Math.min(fog.cloudEnd, end);
        // Preserve a darker night instead of illuminating a mountain at midnight.
        float light = (float)(0.53 + 0.075 * gust - 0.088 * Math.max(0, level.getSkyDarken() - 9));
        var color = fog.color;
        color.x += exposure * (light - 0.035f - color.x);
        color.y += exposure * (light - color.y);
        color.z += exposure * (light + 0.044f - color.z);
        color.w += exposure * (1f - color.w);
    }
}
