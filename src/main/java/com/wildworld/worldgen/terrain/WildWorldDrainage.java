package com.wildworld.worldgen.terrain;

import com.wildworld.worldgen.noise.WildWorldNoise;

import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * Coarse 32-block terrain drainage network covering the 20,000 x 20,000 (-10,000 to +10,000) world.
 * Built once per world seed using Priority-Flood depression handling and downhill flow accumulation,
 * stored in immutable primitive arrays for lock-free thread-safe chunk generation.
 */
public final class WildWorldDrainage {
    public static final int CELL_SIZE = 32;
    public static final int MIN_COORD = -10_000;
    public static final int GRID_SIZE = 625; // 625 * 32 = 20,000 blocks
    private static final int TOTAL_CELLS = GRID_SIZE * GRID_SIZE;

    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
    private static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};

    private static final float TRIBUTARY_FLOW_THRESHOLD = 14.0f;

    private final long meanderSeed;
    private final float[] waterElev;
    private final float[] flowAccum;
    private final byte[] flowDir; // 0..7 neighbor index, -1 = sink (ocean/lake/border)
    private final boolean[] isLakeSink;

    public interface BaseHeightSampler {
        double sampleBaseHeight(double x, double z);
        boolean isDesignatedLakeSink(double x, double z, double baseHeight);
    }

    private record Node(int index, float elev) implements Comparable<Node> {
        @Override
        public int compareTo(Node other) {
            return Float.compare(this.elev, other.elev);
        }
    }

    private WildWorldDrainage(
            long worldSeed,
            float[] waterElev,
            float[] flowAccum,
            byte[] flowDir,
            boolean[] isLakeSink
    ) {
        this.meanderSeed = WildWorldNoise.mixSeed(worldSeed, 909L);
        this.waterElev = waterElev;
        this.flowAccum = flowAccum;
        this.flowDir = flowDir;
        this.isLakeSink = isLakeSink;
    }

    /** Generates the complete 20,000 x 20,000 drainage network once for the given seed. */
    public static WildWorldDrainage build(long worldSeed, BaseHeightSampler sampler) {
        float[] filledElev = new float[TOTAL_CELLS];
        float[] flowAccum = new float[TOTAL_CELLS];
        byte[] flowDir = new byte[TOTAL_CELLS];
        boolean[] isLakeSink = new boolean[TOTAL_CELLS];
        boolean[] visited = new boolean[TOTAL_CELLS];
        int[] inDegree = new int[TOTAL_CELLS];

        Arrays.fill(flowDir, (byte) -1);
        Arrays.fill(flowAccum, 1.0f);

        PriorityQueue<Node> pq = new PriorityQueue<>(GRID_SIZE * 4);

        // 1. Sample macro height on the 32-block grid and seed ocean/border/lake sinks
        for (int gz = 0; gz < GRID_SIZE; gz++) {
            double wz = cellCenter(gz);
            for (int gx = 0; gx < GRID_SIZE; gx++) {
                double wx = cellCenter(gx);
                int idx = gz * GRID_SIZE + gx;
                float h = (float) sampler.sampleBaseHeight(wx, wz);
                filledElev[idx] = h;

                boolean border = gx == 0 || gz == 0 || gx == GRID_SIZE - 1 || gz == GRID_SIZE - 1;
                boolean ocean = h <= 63.0f;
                boolean lake = !ocean && sampler.isDesignatedLakeSink(wx, wz, h);
                if (border || ocean || lake) {
                    isLakeSink[idx] = lake;
                    visited[idx] = true;
                    // Ocean and designated lake beds are filled by the global sea plane.
                    filledElev[idx] = ocean || lake ? 63f : h;
                    pq.add(new Node(idx, filledElev[idx]));
                }
            }
        }

        // 2. Priority-Flood depression handling + downhill flow direction
        while (!pq.isEmpty()) {
            Node curr = pq.poll();
            int idx = curr.index;
            int cx = idx % GRID_SIZE;
            int cz = idx / GRID_SIZE;

            for (int dir = 0; dir < 8; dir++) {
                int nx = cx + DX[dir];
                int nz = cz + DZ[dir];
                if (nx < 0 || nx >= GRID_SIZE || nz < 0 || nz >= GRID_SIZE) {
                    continue;
                }
                int nIdx = nz * GRID_SIZE + nx;
                if (visited[nIdx]) {
                    continue;
                }
                visited[nIdx] = true;
                float nh = filledElev[nIdx];
                if (nh < curr.elev + 0.02f) {
                    nh = curr.elev + 0.02f;
                    filledElev[nIdx] = nh;
                }
                // Neighbor flows into curr (opposite direction)
                flowDir[nIdx] = (byte) ((dir + 4) & 7);
                inDegree[idx]++;
                pq.add(new Node(nIdx, nh));
            }
        }

        // 3. Topological flow accumulation from headwaters down to rivers, lakes, and oceans
        int[] queue = new int[TOTAL_CELLS];
        int head = 0;
        int tail = 0;
        for (int i = 0; i < TOTAL_CELLS; i++) {
            if (inDegree[i] == 0) {
                queue[tail++] = i;
            }
        }
        while (head < tail) {
            int idx = queue[head++];
            byte dir = flowDir[idx];
            if (dir < 0) {
                continue;
            }
            int cx = idx % GRID_SIZE;
            int cz = idx / GRID_SIZE;
            int nx = cx + DX[dir];
            int nz = cz + DZ[dir];
            int nIdx = nz * GRID_SIZE + nx;
            flowAccum[nIdx] += flowAccum[idx];
            if (--inDegree[nIdx] == 0) {
                queue[tail++] = nIdx;
            }
        }

        // Keep the spill surface. Routing through a depression must never climb back out.
        if (tail != TOTAL_CELLS) throw new IllegalStateException("Drainage cycle");
        return new WildWorldDrainage(worldSeed, filledElev, flowAccum, flowDir, isLakeSink);
    }

    int uphillEdges() {
        int uphill = 0;
        for (int i=0;i<TOTAL_CELLS;i++) {
            int d=flowDir[i];
            if (d>=0 && waterElev[i] < waterElev[i+DX[d]+GRID_SIZE*DZ[d]]) uphill++;
        }
        return uphill;
    }
    private static double cellCenter(int g) {
        return MIN_COORD + g * (double) CELL_SIZE + CELL_SIZE * 0.5;
    }

    /**
     * Applies smooth meandering riverbeds, floodplains, deltas, and designated lake basins
     * to the continuous terrain heightfield H(x, z).
     */
    public double applyRiverAndLakeCarve(double x, double z, double baseHeight) {
        return sample(x,z,baseHeight,false);
    }

    double channelHeight(double x,double z) {
        return sample(x,z,1000,true);
    }

    private double sample(double x,double z,double baseHeight,boolean channelOnly) {
        if (baseHeight <= 58.0) {
            return baseHeight;
        }

        // Sub-grid meander offset so rivers curve naturally instead of following 32-block grid lines
        double mx = x + WildWorldNoise.fbm2D(meanderSeed, x * 0.0045, z * 0.0045, 2, 2.0, 0.5) * 14.0;
        double mz = z + WildWorldNoise.fbm2D(meanderSeed + 313L, x * 0.0045, z * 0.0045, 2, 2.0, 0.5) * 14.0;

        int gx = (int) Math.floor((mx - MIN_COORD) / CELL_SIZE);
        int gz = (int) Math.floor((mz - MIN_COORD) / CELL_SIZE);
        if (gx < 0 || gx >= GRID_SIZE || gz < 0 || gz >= GRID_SIZE) {
            return channelOnly ? 0 : baseHeight;
        }

        double bestHeight = baseHeight;

        // Radius can exceed one cell. Include distant segments only when their
        // projected channel or floodplain can reach this column.
        for (int oz = -Math.min(2,gz); oz <= Math.min(2,GRID_SIZE-1-gz); oz++) {
            for (int ox = -Math.min(2,gx); ox <= Math.min(2,GRID_SIZE-1-gx); ox++) {
                int cx = gx + ox;
                int cz = gz + oz;
                int idx = cz * GRID_SIZE + cx;

                float flow = flowAccum[idx];
                if (isLakeSink[idx]) {
                    if(channelOnly)continue;
                    double sx = cellCenter(cx);
                    double sz = cellCenter(cz);
                    double d = Math.hypot(mx - sx, mz - sz);
                    if (d < 36.0) {
                        double t = 1.0 - WildWorldNoise.smoothstep(12.0, 36.0, d);
                        double lakeBed = 44.0; // Deep natural lake basin (19 blocks below sea level)
                        bestHeight = Math.min(bestHeight, WildWorldNoise.lerp(baseHeight, lakeBed, t));
                    }
                    continue;
                }

                if (flow < TRIBUTARY_FLOW_THRESHOLD) {
                    continue;
                }
                byte dir = flowDir[idx];
                if (dir < 0) {
                    continue;
                }

                int nx = cx + DX[dir];
                int nz = cz + DZ[dir];
                int nIdx = nz * GRID_SIZE + nx;

                double ax = cellCenter(cx);
                double az = cellCenter(cz);
                double bx = cellCenter(nx);
                double bz = cellCenter(nz);

                double abx = bx - ax;
                double abz = bz - az;
                double lenSq = abx * abx + abz * abz;
                double proj = lenSq > 0.0 ? WildWorldNoise.clamp(((mx - ax) * abx + (mz - az) * abz) / lenSq, 0.0, 1.0) : 0.0;
                double px = ax + proj * abx;
                double pz = az + proj * abz;
                double dist = Math.hypot(mx - px, mz - pz);

                // Width and depth grow with flow accumulation; widen into deltas near sea level
                double flowNorm = WildWorldNoise.clamp((flow - TRIBUTARY_FLOW_THRESHOLD) / 260.0, 0.0, 1.0);
                double waterLevel = WildWorldNoise.lerp(waterElev[idx], waterElev[nIdx], proj);
                // Keep rivers near sea level in lowlands so they meet oceans naturally
                if (waterLevel <= 76.0) {
                    waterLevel = 63.0;
                } else if (waterLevel < 90.0) {
                    waterLevel = WildWorldNoise.lerp(63.0, waterLevel,
                            WildWorldNoise.smoothstep(76.0, 90.0, waterLevel));
                }
                double deltaFlare = waterLevel <= 65.0 ? WildWorldNoise.smoothstep(68.0, 63.0, baseHeight) * 10.0 : 0.0;
                double channelRadius = 4.5 + flowNorm * 9.5 + deltaFlare;
                double floodplainRadius = Math.min(46.0, channelRadius + 10.0 + flowNorm * 14.0);

                if (dist >= floodplainRadius) {
                    continue;
                }

                double riverDepth = 6.0 + flowNorm * 8.5; // Deep navigable rivers (6 to 14.5 blocks below Y=63)
                double highlandDepth = 2.5 + flowNorm * 2.5;
                // Minecraft fills only below Y63. Keep the connected lowland channel
                // deeply submerged, then taper into a carved highland valley channel above the waterline.
                double valley = WildWorldNoise.smoothstep(63, 79, waterLevel);
                double bedElev = WildWorldNoise.lerp(63 - riverDepth, waterLevel - highlandDepth, valley);

                if(channelOnly) {
                    if(dist<channelRadius*0.65)bestHeight=Math.min(bestHeight,bedElev);
                    continue;
                }
                if (dist < channelRadius) {
                    double t = WildWorldNoise.smoothstep(0.0, channelRadius, dist);
                    // U-shaped riverbed cross-section (t^3) so rivers stay deep across their width
                    double channelElev = WildWorldNoise.lerp(bedElev, waterLevel + 0.6, t * t * t);
                    bestHeight = Math.min(bestHeight, channelElev);
                } else {
                    double f = 1.0 - WildWorldNoise.smoothstep(channelRadius, floodplainRadius, dist);
                    double plainElev = Math.min(baseHeight, waterLevel + 0.6);
                    bestHeight = Math.min(bestHeight, WildWorldNoise.lerp(baseHeight, plainElev, f));
                }
            }
        }

        return channelOnly && bestHeight==1000 ? 0 : bestHeight;
    }
}
