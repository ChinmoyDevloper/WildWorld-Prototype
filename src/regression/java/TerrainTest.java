package com.wildworld.worldgen.terrain;

import java.util.stream.IntStream;

public class TerrainTest {
    public static void main(String[] args) {
        long[] seeds={4074372885718519489L,1,2,3,4,5,6,7,8,9};
        for(long seed:seeds) {
            long start=System.nanoTime();
            var terrain=WildWorldTerrain.forSeed(seed);
            if(terrain.uphillEdges()!=0 || WildWorldTerrain.cacheSize()>2)throw new AssertionError();
            double[] heights=new double[4096];
            for(int i=0;i<heights.length;i++){
                double h=terrain.sampleSurfaceHeight((i%64)*16-512,(i/64)*16-512);
                if(!(h>=0 && h<=300))throw new AssertionError();
                heights[i]=h;
            }
            IntStream.range(0,heights.length).parallel().forEach(k->{
                int i=4095-k;
                if(terrain.sampleSurfaceHeight((i%64)*16-512,(i/64)*16-512)!=heights[i])throw new AssertionError();
            });
            for(int x:new int[]{6144,3584,-8192}){
                if(ChalkBay.placeName(x,6144)==null || ChalkBay.weight(x,6144)!=1 ||
                        terrain.sampleSurfaceHeight(x,6144)!=ChalkBay.height(x,6144))throw new AssertionError();
            }
            System.out.println("Terrain "+seed+" uphill=0 ms="+(System.nanoTime()-start)/1000000);
        }
        WildWorldTerrain.clearCache();
        if(WildWorldTerrain.cacheSize()!=0)throw new AssertionError();
    }
}
