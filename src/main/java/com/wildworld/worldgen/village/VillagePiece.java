package com.wildworld.worldgen.village;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

final class VillagePiece extends StructurePiece {
    static final StructurePieceType TYPE = (ctx, tag) -> new VillagePiece(tag);
    private final boolean water;
    private final String biome;
    private final boolean expanded;
    private final VillagePlan plan;

    VillagePiece(int x, int y, int z, boolean water, String biome, VillagePlan plan) {
        super(TYPE, 0, new BoundingBox(x - 44, y - 56, z - 50, x + 44, y + 24, z + 50));
        this.water = water;
        this.biome = biome;
        expanded = true;
        this.plan = plan;
    }

    private VillagePiece(CompoundTag tag) {
        super(TYPE, tag);
        plan = tag.getIntArray("PlanV1").map(VillagePlan::decode).orElse(null);
        water = tag.getBooleanOr("Water", false);
        expanded = tag.getBooleanOr("Expanded", false);
        biome = tag.getStringOr("Style", "temperate_plains_hills");
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        if (plan != null) tag.putIntArray("PlanV1",plan.encode());
        tag.putBoolean("Water", water);
        tag.putString("Style", biome);
        tag.putBoolean("Expanded", expanded);
    }

    @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                     RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
        // Structure pieces can be processed concurrently. Keep the builder local to this chunk.
        // Older, partially generated pieces must retain their original footprint.
        boolean compact = boundingBox.getXSpan() == 45;
        var builder = new VillageBuilder(level, clip, new BlockPos(boundingBox.minX() + (compact ? 22 : 44), boundingBox.minY() + 56,
                boundingBox.minZ() + (compact ? 26 : 50)), water, biome);
        if(plan!=null)builder.build(plan);
        else builder.build(compact, expanded);
    }
}
