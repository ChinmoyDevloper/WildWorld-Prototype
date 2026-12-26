package com.wildworld.worldgen.noise;

/**
 * Deterministic, stateless 2D gradient noise, FBM, ridged multifractal, and domain-warping utilities.
 * Thread-safe and allocation-free during chunk generation.
 */
public final class WildWorldNoise {
    private static final double[] GRAD_X = {1, -1, 1, -1, 1, -1, 0, 0};
    private static final double[] GRAD_Z = {1, 1, -1, -1, 0, 0, 1, -1};

    private WildWorldNoise() {
    }

    public static long mixSeed(long seed, long salt) {
        long z = seed ^ (salt * 0x9E3779B97F4A7C15L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int hash2D(long seed, int ix, int iz) {
        long h = seed ^ (ix * 374761393L) ^ (iz * 668265263L);
        h = (h ^ (h >>> 13)) * 1274126177L;
        return (int) (h ^ (h >>> 16));
    }

    /** Quintic smoothstep interpolation curve (C2 continuous). */
    public static double quintic(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    public static double smoothstep(double edge0, double edge1, double x) {
        double t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static double clamp(double v, double min, double max) {
        return v < min ? min : (v > max ? max : v);
    }

    /** Smooth minimum for blending channels and valleys without sharp creases. */
    public static double smin(double a, double b, double k) {
        double h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
        return lerp(b, a, h) - k * h * (1.0 - h);
    }

    /** Smooth 2D gradient noise in approximately [-1.0, +1.0]. */
    public static double noise2D(long seed, double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;

        double u = quintic(fx);
        double v = quintic(fz);

        int g00 = hash2D(seed, ix, iz) & 7;
        int g10 = hash2D(seed, ix + 1, iz) & 7;
        int g01 = hash2D(seed, ix, iz + 1) & 7;
        int g11 = hash2D(seed, ix + 1, iz + 1) & 7;

        double n00 = GRAD_X[g00] * fx + GRAD_Z[g00] * fz;
        double n10 = GRAD_X[g10] * (fx - 1.0) + GRAD_Z[g10] * fz;
        double n01 = GRAD_X[g01] * fx + GRAD_Z[g01] * (fz - 1.0);
        double n11 = GRAD_X[g11] * (fx - 1.0) + GRAD_Z[g11] * (fz - 1.0);

        double nx0 = lerp(n00, n10, u);
        double nx1 = lerp(n01, n11, u);
        return lerp(nx0, nx1, v);
    }

    /** Fractal Brownian Motion in approximately [-1.0, +1.0]. */
    public static double fbm2D(long seed, double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * noise2D(seed + i * 1013L, x * freq, z * freq);
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return norm > 0.0 ? sum / norm : 0.0;
    }

    /**
     * Ridged multifractal noise in [0.0, 1.0], producing sharp alpine ridges
     * where inner noise crosses zero.
     */
    public static double ridged2D(long seed, double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double weight = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            double n = 1.0 - Math.abs(noise2D(seed + i * 2027L, x * freq, z * freq));
            n = n * n * weight;
            weight = clamp(n * 1.6, 0.0, 1.0);
            sum += n * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return norm > 0.0 ? clamp(sum / norm, 0.0, 1.0) : 0.0;
    }
}
