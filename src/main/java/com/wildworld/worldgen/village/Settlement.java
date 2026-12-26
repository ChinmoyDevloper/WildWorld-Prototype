package com.wildworld.worldgen.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildworld.worldgen.biome.WildWorldBiomeSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public final class Settlement extends Structure {
    private static final MapCodec<Settlement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), Codec.BOOL.fieldOf("water").forGetter(s -> s.water)
    ).apply(i, Settlement::new));
    private static final StructureType<Settlement> TYPE = () -> CODEC;
    private final boolean water;

    public static void register() {
        Identifier id = Identifier.fromNamespaceAndPath("wildworld", "settlement");
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, id, TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, id, VillagePiece.TYPE);
    }

    private Settlement(StructureSettings settings, boolean water) {
        super(settings);
        this.water = water;
    }

    @Override public StructureType<?> type() { return TYPE; }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!(ctx.biomeSource() instanceof WildWorldBiomeSource)) return Optional.empty();
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        if (Math.abs(x) > 9940 || Math.abs(z) > 9940) return Optional.empty();
        // WildWorld depth is (surface height - y) / 128. Sample without loading neighbouring chunks.
        var depth = ctx.climateSampler().depth();
        int surface = (int)Math.floor(depth.sampleValue(x, 0, z) * 128);
        if (water != (surface < 62)) return Optional.empty();
        // Water villages are intentionally rare: 30% chance on valid water sites.
        if (water) {
            long h = com.wildworld.worldgen.noise.WildWorldNoise.mixSeed(ctx.seed(), (((long) x) << 32) ^ (z & 0xFFFFFFFFL));
            if (Math.floorMod(h, 10) >= 3) return Optional.empty();
        }
        int deck = water ? 64 : Math.max(63, surface);
        for (int dx = -40; dx <= 40; dx += 10) {
            for (int dz = -48; dz <= 48; dz += 8) {
                double h = depth.sampleValue(x + dx, 0, z + dz) * 128;
                if (water ? h >= 63 : h < deck - 8 || h > deck + 5) return Optional.empty();
            }
        }
        // Keep all villages in distinct lowland/valley areas — never on mountains or in snowfall biomes.
        if (!water && deck > 142) return Optional.empty();
        String biome = ctx.noiseBiomeResolver().getNoiseBiome(x >> 2, deck >> 2, z >> 2)
                .unwrapKey().orElseThrow().identifier().getPath();
        if (biome.equals("himalayan_valley")
                || biome.equals("alpine_glacier_mountains")
                || biome.equals("arctic_fjords")
                || biome.equals("frozen_wild_ocean")) {
            return Optional.empty();
        }
        long layoutSeed = com.wildworld.worldgen.noise.WildWorldNoise.mixSeed(ctx.seed(), ((long)x<<32) ^ (z&0xffffffffL));
        VillagePlan plan=VillagePlan.create(layoutSeed,(dx,dz)->water ? 0 :
                (int)Math.round(depth.sampleValue(x+dx,0,z+dz)*128)-deck);
        if(plan==null)return Optional.empty();
        if(water)plan.boardwalkEdges();
        for(var lot:plan.lots) {
            for(int a=-5;a<=7;a+=3)for(int b=-6;b<=6;b+=3){
                double h=depth.sampleValue(x+lot.x()+a,0,z+lot.z()+b)*128;
                double diff=h-deck-lot.rise();
                if(water ? h>=63 || h<9 : diff < -5 || diff>4)return Optional.empty();
            }
        }
        return Optional.of(new GenerationStub(new BlockPos(x, deck, z),
                pieces -> pieces.addPiece(new VillagePiece(x, deck, z, water, biome, plan))));
    }
}
