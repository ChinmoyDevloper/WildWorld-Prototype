package com.wildworld.worldgen.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static net.minecraft.world.level.block.Blocks.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

final class VillageBuilder {
    private record Style(Block frame, Block plaster, Block stairs, Block boards, Block stripe) {
        static Style forBiome(String name) {
            return switch (name) {
                case "alpine_glacier_mountains" -> new Style(SPRUCE_LOG, STONE_BRICKS, DARK_OAK_STAIRS, SPRUCE_PLANKS, WOOL.pick(DyeColor.BLUE));
                case "arctic_fjords" -> new Style(STRIPPED_SPRUCE_LOG, DYED_TERRACOTTA.pick(DyeColor.WHITE), SPRUCE_STAIRS, SPRUCE_PLANKS, WOOL.pick(DyeColor.CYAN));
                case "autumn_forest" -> new Style(DARK_OAK_LOG, DYED_TERRACOTTA.pick(DyeColor.WHITE), BRICK_STAIRS, OAK_PLANKS, WOOL.pick(DyeColor.ORANGE));
                case "blossom_meadow" -> new Style(CHERRY_LOG, DYED_TERRACOTTA.pick(DyeColor.WHITE), CHERRY_STAIRS, CHERRY_PLANKS, WOOL.pick(DyeColor.PINK));
                case "chalk_cliffs" -> new Style(OAK_LOG, CALCITE, BRICK_STAIRS, OAK_PLANKS, WOOL.pick(DyeColor.BLUE));
                case "charred_woodlands" -> new Style(DARK_OAK_LOG, TUFF_BRICKS, DARK_OAK_STAIRS, DARK_OAK_PLANKS, WOOL.pick(DyeColor.RED));
                case "deep_wild_ocean" -> new Style(SPRUCE_LOG, BIRCH_PLANKS, SPRUCE_STAIRS, OAK_PLANKS, WOOL.pick(DyeColor.BLUE));
                case "dry_steppe" -> new Style(ACACIA_LOG, SANDSTONE, ACACIA_STAIRS, ACACIA_PLANKS, WOOL.pick(DyeColor.YELLOW));
                case "forest_archipelago" -> new Style(OAK_LOG, BIRCH_PLANKS, DARK_OAK_STAIRS, SPRUCE_PLANKS, WOOL.pick(DyeColor.GREEN));
                case "frozen_wild_ocean" -> new Style(SPRUCE_LOG, CALCITE, DARK_OAK_STAIRS, SPRUCE_PLANKS, WOOL.pick(DyeColor.LIGHT_BLUE));
                case "golden_conifer_highlands" -> new Style(SPRUCE_LOG, DYED_TERRACOTTA.pick(DyeColor.YELLOW), SPRUCE_STAIRS, OAK_PLANKS, WOOL.pick(DyeColor.YELLOW));
                case "lush_river_valley" -> new Style(OAK_LOG, DYED_TERRACOTTA.pick(DyeColor.WHITE), MANGROVE_STAIRS, OAK_PLANKS, WOOL.pick(DyeColor.LIME));
                case "red_canyonlands" -> new Style(ACACIA_LOG, TERRACOTTA, RED_SANDSTONE_STAIRS, ACACIA_PLANKS, WOOL.pick(DyeColor.ORANGE));
                case "redwood_forest" -> new Style(DARK_OAK_LOG, SPRUCE_PLANKS, DARK_OAK_STAIRS, SPRUCE_PLANKS, WOOL.pick(DyeColor.GREEN));
                case "tropical_archipelago" -> new Style(JUNGLE_LOG, BAMBOO_PLANKS, JUNGLE_STAIRS, JUNGLE_PLANKS, WOOL.pick(DyeColor.CYAN));
                case "volcanic_barrens" -> new Style(POLISHED_BASALT, TUFF_BRICKS, BLACKSTONE_STAIRS, DARK_OAK_PLANKS, WOOL.pick(DyeColor.RED));
                case "wetland_marsh" -> new Style(MANGROVE_LOG, MUD_BRICKS, MANGROVE_STAIRS, MANGROVE_PLANKS, WOOL.pick(DyeColor.PURPLE));
                default -> new Style(STRIPPED_OAK_LOG, DYED_TERRACOTTA.pick(DyeColor.WHITE), SPRUCE_STAIRS, OAK_PLANKS, WOOL.pick(DyeColor.RED));
            };
        }
    }

    private final WorldGenLevel level;
    private final BoundingBox clip;
    private final BlockPos center;
    private final boolean water;
    private final Style style;

    VillageBuilder(WorldGenLevel level, BoundingBox clip, BlockPos center, boolean water, String biome) {
        this.level = level;
        this.clip = clip;
        this.center = center;
        this.water = water;
        this.style = Style.forBiome(biome);
    }

    private void put(int x, int y, int z, Block b) { put(x, y, z, b.defaultBlockState()); }

    private void put(int x, int y, int z, BlockState state) {
        BlockPos p = center.offset(x, y+rise, z);
        if (clip.isInside(p)) level.setBlock(p, state, 2);
    }

    private void floor(int x, int z, Block block, boolean pile, int clear) {
        BlockPos p = center.offset(x, rise, z);
        if (!clip.isInside(p)) return;
        if (!water || pile) {
            for (int y = 1; y <= (water ? 56 : 12); y++) {
                var below = level.getBlockState(p.below(y));
                if (below.isSolidRender() && !below.is(ICE)) break;
                put(x, -y, z, water ? style.frame : planned && y>1 ? STONE : COBBLESTONE);
            }
        }
        put(x, 0, z, block);
        for (int y = 1; y <= clear; y++) {
            if (!level.getBlockState(p.above(y)).isAir()) put(x, y, z, AIR);
        }
    }

    private boolean compact;

    private boolean expanded;

    void build(boolean compact, boolean expanded) {
        this.expanded = expanded;
        this.compact = compact;
        if (!compact) {
            town();
            return;
        }
        for (int x = -22; x <= 22; x++) {
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(z) <= 2 || Math.abs(x) <= 4 || Math.abs(Math.abs(x) - 15) <= 2)
                    floor(x, z, water ? style.boards : STONE_BRICKS, x % 5 == 0 && Math.abs(z) == 2, 6);
            }
        }
        Block[] jobs = {BLAST_FURNACE, COMPOSTER, LECTERN, FLETCHING_TABLE, BARREL, CARTOGRAPHY_TABLE};
        int index = 0;
        for (int sign : new int[]{-1, 1}) {
            for (int x : new int[]{-15, 0, 15}) {
                house(x, sign, jobs[index], index, water ? 20 : 12);
                index++;
            }
            stall(7 * sign, sign, sign < 0 ? style.stripe : WOOL.pick(DyeColor.GREEN));
            garden(-7 * sign, sign);
        }
        put(0, 1, 0, STONE_BRICKS);
        put(0, 2, 0, BELL);
        for (int x : new int[]{-21, -11, 11, 21}) {
            for (int z : new int[]{-2, 2}) {
                put(x, 1, z, OAK_FENCE);
                put(x, 2, z, OAK_FENCE);
                put(x, 3, z, LANTERN);
            }
        }
    }

    private boolean intersects(int x1, int z1, int x2, int z2) {
        return center.getX()+x2 >= clip.minX() && center.getX()+x1 <= clip.maxX()
                && center.getZ()+z2 >= clip.minZ() && center.getZ()+z1 <= clip.maxZ();
    }

    private void road(int x1, int z1, int x2, int z2) {
        if (!intersects(x1,z1,x2,z2)) return;
        for (int x=x1; x<=x2; x++) for (int z=z1; z<=z2; z++) {
            Block paving = (x*31+z*17)%5 == 0 ? COBBLESTONE : STONE_BRICKS;
            boolean pier = (x%5==0 && (z==z1 || z==z2)) || (z%5==0 && (x==x1 || x==x2));
            floor(x,z,water ? style.boards : paving,pier,7);
        }
    }

    private void lamp(int x, int z) {
        put(x,1,z,style.frame);
        put(x,2,z,OAK_FENCE);
        put(x,3,z,LANTERN);
    }

    private int rise;
    private boolean planned;

    void build(VillagePlan plan) {
        planned = expanded = true;
        var path=plan.paving;
        for(int i=0;i<path.length;i++) {
            if(path[i]==VillagePlan.EMPTY)continue;
            int x=VillagePlan.x(i), z=VillagePlan.z(i);
            if(!intersects(x,z,x,z))continue;
            if(path[i]==VillagePlan.RAIL) {
                rise=0;
                floor(x,z,style.boards,Math.floorMod(x+z,5)==0,4);
                put(x,1,z,OAK_FENCE);
                if(Math.floorMod(x+z,9)==0)put(x,2,z,LANTERN);
                continue;
            }
            rise=path[i];
            boolean edge=false;
            Direction up=null;
            for(var dir:Direction.Plane.HORIZONTAL) {
                int y=path[VillagePlan.at(x+dir.getStepX(),z+dir.getStepZ())];
                if(y==VillagePlan.EMPTY || y==VillagePlan.RAIL)edge=true;
                if(y==rise+1)up=dir;
            }
            Block pavement=water?style.boards:Math.floorMod(x*31+z*17,5)==0?COBBLESTONE:STONE_BRICKS;
            floor(x,z,pavement,edge && Math.floorMod(x+z,4)==0,8);
            if(up!=null)put(x,1,z,STONE_BRICK_STAIRS.defaultBlockState().setValue(HORIZONTAL_FACING,up));
        }
        rise=0;
        for(int s:new int[]{-1,1}) {
            stall(8*s,s,s<0?style.stripe:WOOL.pick(DyeColor.CYAN));
            garden(-16*s,s,35);
            lamp(4*s,4*s);
            for(int y=1;y<=4;y++)put(2*s,y,0,style.frame);
        }
        for(int x=-2;x<=2;x++)put(x,4,0,style.frame);
        put(0,3,0,BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT,BellAttachType.CEILING));
        Block[] jobs={COMPOSTER,LECTERN,BLAST_FURNACE,FLETCHING_TABLE,BARREL,CARTOGRAPHY_TABLE,
                LOOM,SMOKER,SMITHING_TABLE,STONECUTTER,GRINDSTONE,COMPOSTER,BARREL};
        int i=0;
        for(var lot:plan.lots){
            rise=lot.rise();
            houseAt(lot.x(),lot.z(),lot.face(),jobs[i++],lot.style());
        }
    }

    // Legacy layout for saved pieces without a blueprint.
    private void town() {
        // Central market plaza around the meeting bell
        road(-5, -5, 5, 5);
        Block[] jobs = {BLAST_FURNACE, COMPOSTER, LECTERN, FLETCHING_TABLE, BARREL,
                CARTOGRAPHY_TABLE, LOOM, SMOKER, SMITHING_TABLE, STONECUTTER,
                GRINDSTONE, COMPOSTER, BARREL, LECTERN};

        // Deterministically scatter 11..13 buildings organically around the plaza (no rigid rows/columns)
        long seed = com.wildworld.worldgen.noise.WildWorldNoise.mixSeed(
                (((long) center.getX()) << 32) ^ (center.getZ() & 0xFFFFFFFFL), 44491L);
        java.util.Random rng = new java.util.Random(seed);

        int targetCount = 11 + rng.nextInt(3); // 11..13 varied buildings
        int[] hx = new int[targetCount];
        int[] hz = new int[targetCount];
        int[] hs = new int[targetCount];
        int placed = 0;

        for (int attempt = 0; attempt < 260 && placed < targetCount; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double radius = 15.0 + rng.nextDouble() * 25.0; // 15..40 blocks from plaza
            int cx = (int) Math.round(Math.cos(angle) * radius);
            int cz = (int) Math.round(Math.sin(angle) * radius);
            if (Math.abs(cx) > 34 || Math.abs(cz) > 39) continue;
            if (Math.abs(cx) < 10 && Math.abs(cz) < 12) continue; // keep plaza open

            // Reject overlaps with existing houses (keep generous organic spacing)
            boolean overlap = false;
            for (int i = 0; i < placed; i++) {
                int dx = cx - hx[i];
                int dz = cz - hz[i];
                if (Math.abs(dx) < 15 && Math.abs(dz) < 16) {
                    overlap = true;
                    break;
                }
            }
            if (overlap) continue;

            hx[placed] = cx;
            hz[placed] = cz;
            // Face roughly toward the central plaza (s = +1 faces NORTH toward -Z, s = -1 faces SOUTH toward +Z)
            hs[placed] = cz >= 0 ? 1 : -1;
            placed++;
        }

        // Branching footpaths / boardwalks from the central plaza to each scattered house
        for (int i = 0; i < placed; i++) {
            int cx = hx[i];
            int cz = hz[i];
            int s = hs[i];
            int frontZ = cz - 6 * s;
            // L-shaped organic path: bend horizontally or vertically based on index
            if ((i & 1) == 0) {
                road(Math.min(0, cx) - 1, -1, Math.max(0, cx) + 1, 1);
                road(cx - 1, Math.min(0, frontZ), cx + 1, Math.max(0, frontZ));
            } else {
                road(-1, Math.min(0, frontZ) - 1, 1, Math.max(0, frontZ) + 1);
                road(Math.min(0, cx), frontZ - 1, Math.max(0, cx), frontZ + 1);
            }
            // Street lamp near branch junction
            lamp(cx + (cx >= 0 ? -2 : 2), frontZ);
        }

        // Build each scattered house (windmill, turrets, workshops, florist shops, cottages) + villager
        for (int i = 0; i < placed; i++) {
            int styleIndex = (i == 0) ? 12 : i; // guarantee a landmark windmill on house 0
            houseAt(hx[i], hz[i], hs[i], jobs[i % jobs.length], styleIndex);
        }

        // Scatter 2 market stalls near the plaza edges & 2 small wheat gardens on the outskirts
        stall(-8, -1, style.stripe);
        stall(8, 1, WOOL.pick(DyeColor.CYAN));
        for (int g = 0; g < 2; g++) {
            int gx = (g == 0 ? -26 : 26) + rng.nextInt(9) - 4;
            int gs = g == 0 ? 1 : -1;
            boolean clear = true;
            for (int i = 0; i < placed; i++) {
                if (Math.abs(gx - hx[i]) < 10 && Math.abs(gs * 35 - hz[i]) < 12) {
                    clear = false;
                    break;
                }
            }
            if (clear) garden(gx, gs, 32);
        }

        // Plaza lanterns and hanging meeting bell
        for (int lx : new int[]{-5, 5}) {
            for (int lz : new int[]{-5, 5}) {
                lamp(lx, lz);
            }
        }
        for (int x : new int[]{-2, 2}) {
            for (int y = 1; y <= 4; y++) put(x, y, 0, style.frame);
        }
        for (int x = -2; x <= 2; x++) put(x, 4, 0, style.frame);
        put(0, 3, 0, BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));

        // Spawn 2 plaza villagers at the meeting bell so every village & water village is immediately alive
        for (int px : new int[]{-1, 1}) {
            BlockPos plaza = center.offset(px, 1, 1);
            if (clip.isInside(plaza)) {
                var villager = EntityTypes.VILLAGER.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                if (villager != null) {
                    villager.snapTo(plaza, 0, 0);
                    villager.finalizeSpawn(level, level.getCurrentDifficultyAt(plaza), EntitySpawnReason.STRUCTURE, null);
                    villager.setPersistenceRequired();
                    level.addFreshEntity(villager);
                }
            }
        }
    }

    private void houseAt(int cx, int cz, int s, Block job, int index) {
        if (!intersects(cx - 9, cz - 9, cx + 9, cz + 9)) return;
        houseBody(cx, cz, s, job, index);
    }

    private void house(int cx, int s, Block job, int index, int depth) {
        int cz = s * depth;
        int start = compact ? 6 : depth > 30 ? 35 : 3;
        if (!intersects(cx-8,Math.min(start*s,cz+6*s),cx+8,Math.max(start*s,cz+6*s))) return;
        if (!water && !compact)
            road(cx-1,Math.min(start*s,cz-7*s),cx+1,Math.max(start*s,cz-7*s));
        if (water) {
            // Open channels between the market pier and individual stilt houses.
            for (int d = start; d <= depth-7; d++) {
                for (int dx = -1; dx <= 1; dx++) {
                    floor(cx + dx, s*d, style.boards, dx != 0 && d % 4 == 0, 4);
                    if (dx != 0) {
                        put(cx + dx, 1, s*d, OAK_FENCE);
                        if (d == 8) put(cx + dx, 2, s*d, LANTERN);
                    }
                }
            }
        }
        houseBody(cx, cz, s, job, index);
    }

    private void houseBody(int cx, int cz, int s, Block job, int index) {
        boolean mill = compact ? index == 1 : index == 12;
        int eave = mill ? 10 : compact ? (index == 4 || index == 2 ? 7 : 4) : (index % 3 == 0 ? 4 : 8);
        boolean crossRoof = !compact && (index == 0 || index == 6 || index == 9 || index == 11);
        if (expanded && !mill) {
            eave = switch (index) {
                case 0, 8, 13, 16 -> 4;
                case 4, 5, 9, 15 -> 9;
                default -> 8;
            };
            crossRoof = index == 0 || index == 5 || index == 8 || index == 11 || index == 15;
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -6; z <= 5; z++) {
                floor(cx + x, cz + s*z, style.boards, x % 4 == 0 && z % 4 == 0, eave + 5);
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) != 4 && Math.abs(z) != 4) continue;
                boolean post = Math.abs(x) == 4 && Math.abs(z) == 4 || z == -4 && Math.abs(x) == 1;
                for (int y = 1; y <= eave + 4 - Math.abs(crossRoof ? z : x); y++) {
                    Block wall = post || y == eave || y == 4 ? style.frame : y == 1 ? STONE_BRICKS : style.plaster;
                    if (!post && (y == 2 || y == 3 || y == 6) && (Math.abs(x) == 2 || z == 0)) wall = GLASS;
                    if (y == eave + 2 && x == 0) wall = GLASS;
                    if (!compact) {
                        if (y == 1 && !post) wall = index % 2 == 0 ? BRICKS : COBBLESTONE;
                        if (Math.abs(x)==4 && (z == -2 || z == 2)) wall = style.frame;
                        if (Math.abs(x)==4 && Math.abs(z)<=1 && (y==2 || y==3 || y==6 || y==7)) wall = GLASS;
                        if (Math.abs(z)==4 && y==7 && Math.abs(x)==2) wall = GLASS;
                    }
                    put(cx+x, y, cz+s*z, wall);
                }
            }
        }
        for (int z = -5; z <= 5; z++) {
            for (int x = -5; x <= 5; x++) {
                int pitch = crossRoof ? z*s : x;
                int y = eave + 5 - Math.abs(pitch);
                boolean trim = !compact && Math.abs(crossRoof ? x : z) == 5;
                Direction facing = crossRoof ? (pitch < 0 ? Direction.SOUTH : Direction.NORTH)
                        : (pitch < 0 ? Direction.EAST : Direction.WEST);
                Block tile = trim ? DARK_OAK_STAIRS : style.stairs;
                put(cx+x, y, cz+s*z, pitch == 0 ? style.frame.defaultBlockState()
                        : tile.defaultBlockState().setValue(HORIZONTAL_FACING, facing));
                if (trim && pitch == 0) put(cx+x,y+1,cz+s*z,DARK_OAK_SLAB);
            }
        }
        var door = OAK_DOOR.defaultBlockState().setValue(HORIZONTAL_FACING, s > 0 ? Direction.NORTH : Direction.SOUTH);
        put(cx, 1, cz-4*s, door);
        put(cx, 2, cz-4*s, door.setValue(DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        put(cx-3, 1, cz-5*s, style.frame);
        put(cx-3, 2, cz-5*s, LANTERN);
        put(cx+3, 1, cz-5*s, OAK_PLANKS);
        put(cx+3, 2, cz-5*s, POTTED_POPPY);
        put(cx-3, 1, cz+2*s, job);
        put(cx-3, 1, cz+3*s, BOOKSHELF);
        put(cx-3, 2, cz+3*s, LANTERN);
        for (int x : new int[]{1,3}) {
            var bed = BED.pick(DyeColor.RED).defaultBlockState().setValue(HORIZONTAL_FACING, s > 0 ? Direction.SOUTH : Direction.NORTH);
            put(cx+x, 1, cz+2*s, bed);
            put(cx+x, 1, cz+3*s, bed.setValue(BED_PART, BedPart.HEAD));
        }
        if (eave > 4) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) put(cx+x, 4, cz+z, style.boards);
                put(cx+x, 4, cz-5*s, style.boards);
                put(cx+x, 5, cz-5*s, OAK_FENCE);
            }
            put(cx, 6, cz-4*s, GLASS);
            put(cx-2, 6, cz-5*s, LANTERN);
            put(cx+2, 6, cz-5*s, LANTERN);
            // A hatch in the loft floor and a ladder against the back wall.
            for (int y = 1; y <= 4; y++)
                put(cx, y, cz+3*s, LADDER.defaultBlockState()
                        .setValue(HORIZONTAL_FACING, s > 0 ? Direction.NORTH : Direction.SOUTH));
        }
        if (!compact) {
            // Projecting window boxes, timber lintels and bracketed porch.
            for (int dx : new int[]{-2,2}) {
                put(cx+dx,1,cz-5*s,style.boards);
                put(cx+dx,2,cz-5*s,dx<0 ? POTTED_DANDELION : POTTED_AZURE_BLUET);
                put(cx+dx,3,cz-5*s,SPRUCE_SLAB);
            }
            for (int dx=-1;dx<=1;dx++)
                put(cx+dx,3,cz-5*s,style.stairs.defaultBlockState()
                        .setValue(HORIZONTAL_FACING,s>0 ? Direction.SOUTH : Direction.NORTH));
            if (index == 2 || index == 7 || index == 10) turret(cx,cz,s);
            if (index == 4 || index == 5 || index == 9) workshop(cx,cz,s);
        }
        if (mill && !compact) {
            for (int i=0; i<4; i++) {
                int dx = i==0 ? 1 : i==2 ? -1 : 0;
                int dy = i==1 ? 1 : i==3 ? -1 : 0;
                for (int r=1;r<=6;r++) {
                    int bend = r / 2;
                    int x = cx + dx*r - dy*bend, y = 11 + dy*r + dx*bend;
                    put(x,y,cz-7*s,style.frame);
                    if (r>=2) {
                        put(x+dy,y-dx,cz-7*s,WOOL.pick(DyeColor.WHITE));
                        put(x+dy*2,y-dx*2,cz-7*s,WOOL.pick(DyeColor.WHITE));
                    }
                }
            }
            for (int d=5;d<=7;d++) put(cx,11,cz-d*s,STRIPPED_OAK_LOG);
        } else if (mill) {
            for (int i = 0; i < 4; i++) {
                int dx = i == 0 ? 1 : i == 2 ? -1 : 0, dy = i == 1 ? 1 : i == 3 ? -1 : 0;
                for (int r = 1; r <= 5; r++) {
                    put(cx+dx*r, 10+dy*r, cz-6*s, style.frame);
                    if (r >= 2) put(cx+dx*r-dy, 10+dy*r+dx, cz-6*s, WOOL.pick(DyeColor.WHITE));
                }
            }
            put(cx, 10, cz-5*s, style.frame);
            put(cx, 10, cz-6*s, STRIPPED_OAK_LOG);
        } else {
            for (int y = 1; y <= eave+4; y++) put(cx-3, y, cz-2*s, BRICKS);
            put(cx-3, eave+5, cz-2*s, CAMPFIRE);
            if (!compact) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    put(cx-3+dir.getStepX(),eave+5,cz-2*s+dir.getStepZ(),
                            SPRUCE_TRAPDOOR.defaultBlockState().setValue(OPEN,true).setValue(HORIZONTAL_FACING,dir));
                }
                put(cx-3,eave+6,cz-2*s,BRICK_SLAB);
            }
        }
        if (expanded && !mill) facade(cx,cz,s,index,eave,crossRoof);
        if (planned && water) {
            for(int dx=-5;dx<=5;dx++){
                put(cx+dx,1,cz+5*s,OAK_FENCE);
                if(Math.abs(dx)>2)put(cx+dx,1,cz-6*s,OAK_FENCE);
            }
            for(int dz=-5;dz<5;dz++) {
                put(cx-5,1,cz+s*dz,OAK_FENCE);
                if(index!=4 && index!=5 && index!=9 && index!=2 && index!=7 && index!=10)
                    put(cx+5,1,cz+s*dz,OAK_FENCE);
            }
        }
        BlockPos spawn = center.offset(cx, 1+rise, cz);
        if (clip.isInside(spawn)) {
            var villager = EntityTypes.VILLAGER.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (villager != null) {
                villager.snapTo(spawn, 0, 0);
                villager.finalizeSpawn(level, level.getCurrentDifficultyAt(spawn), EntitySpawnReason.STRUCTURE, null);
                villager.setPersistenceRequired();
                level.addFreshEntity(villager);
            }
        }
    }

    // Coordinates face the street on both sides of town. Keep the entrance aisle open.
    private void facade(int cx, int cz, int s, int index, int eave, boolean crossRoof) {
        Direction out = s > 0 ? Direction.NORTH : Direction.SOUTH;
        int front = cz-4*s, sill = front-s, porch = sill-s;
        boolean shop = index == 0 || index == 8;
        boolean masonry = index == 4 || index == 5 || index == 9 || index == 15;
        Block render = index%3 == 2 ? style.plaster : DYED_TERRACOTTA.pick(DyeColor.WHITE);
        Block oak = STRIPPED_OAK_LOG;
        BlockState shutter = SPRUCE_TRAPDOOR.defaultBlockState()
                .setValue(OPEN,true).setValue(HORIZONTAL_FACING,out);
        BlockState canopy = OAK_STAIRS.defaultBlockState().setValue(HORIZONTAL_FACING,out.getOpposite());
        // Recessed plaster bays, stone plinth and continuous timber tie beam.
        for (int x=-3; x<=3; x++) {
            int a=Math.abs(x);
            for (int y=1;y<eave;y++) {
                if (a==0 && y<=2) continue;
                Block b = y==4 ? oak : y==1 ? (masonry ? STONE_BRICKS : BRICKS)
                        : masonry && y<4 ? COBBLESTONE : render;
                if (a==1 && y<=3) b=oak;
                if (a==2 && (y==2 || y==3 || y==6 || y==7)) b=GLASS;
                if (y>=5 && a==0) b=oak;
                put(cx+x,y,front,b);
            }
            // Replace the continuous balcony with individual shuttered windows.
            for(int y=1;y<eave;y++) put(cx+x,y,sill,AIR);
        }
        for (int side : new int[]{-1,1}) {
            int window=cx+2*side;
            put(window,1,sill,shop ? BARREL : SPRUCE_PLANKS);
            put(window,2,sill,side<0 ? POTTED_DANDELION : POTTED_POPPY);
            put(cx+3*side,2,sill,shutter);
            put(cx+3*side,3,sill,shutter);
            put(cx+side,1,sill,BRICKS);
            put(cx+side,2,sill,OAK_FENCE);
            put(cx+side,3,sill,oak);
            if (eave>4) {
                for(int a=1;a<=3;a++) {
                    put(cx+a*side,5,sill,SPRUCE_SLAB.defaultBlockState()
                            .setValue(SLAB_TYPE,net.minecraft.world.level.block.state.properties.SlabType.TOP));
                    if(a!=2) for(int y=6;y<=7;y++) put(cx+a*side,y,sill,shutter);
                }
                put(window,6,sill,side<0 ? POTTED_AZURE_BLUET : POTTED_POPPY);
            }
        }
        put(cx,3,sill,oak);
        for(int x=-2;x<=2;x++) {
            put(cx+x,4,sill,style.boards);
            put(cx+x,3,porch,canopy);
            if(Math.abs(x)==2) {
                put(cx+x,1,porch,STONE_BRICKS);
                put(cx+x,2,porch,OAK_FENCE);
            }
        }
        put(cx-1,2,porch,LANTERN.defaultBlockState().setValue(HANGING,true));
        if (masonry) {
            workshopFront(cx,cz,s,out,eave);
            return;
        }
        if (shop) {
            // Wide florist's window and striped flower box under the low eaves.
            for(int x=1;x<=3;x++) {
                put(cx+x,2,front,GLASS);
                put(cx+x,1,sill,SPRUCE_PLANKS);
                put(cx+x,2,sill,x==1 ? POTTED_POPPY : x==2 ? POTTED_AZURE_BLUET : POTTED_DANDELION);
                put(cx+x,1,porch,shutter);
                put(cx+x,2,porch,AIR);
                put(cx+x,3,porch,canopy);
            }
        } else if (crossRoof) {
            // A framed dormer projects through the long roof slope.
            for(int d=2;d<=5;d++) for(int x=-2;x<=2;x++) {
                int y=eave+4-Math.abs(x);
                for(int h=eave+5-d;h<y;h++)
                    put(cx+x,h,cz-s*d,x==0 ? GLASS : oak);
                if(y>=eave+5-d) put(cx+x,y,cz-s*d,x==0 ? SPRUCE_PLANKS.defaultBlockState()
                        : SPRUCE_STAIRS.defaultBlockState().setValue(HORIZONTAL_FACING,x<0 ? Direction.EAST : Direction.WEST));
            }
        } else {
            // Cream gable with a projecting oak frame and a small attic light.
            for(int x=-3;x<=3;x++) {
                for(int h=1;h<=4-Math.abs(x);h++)
                    put(cx+x,eave+h,front,Math.abs(x)==1 ? oak : x==0 && h<=2 ? GLASS : render);
                put(cx+x,eave,sill,oak);
            }
            put(cx,eave+1,sill,SPRUCE_TRAPDOOR.defaultBlockState());
        }
    }

    private void workshopFront(int cx, int cz, int s, Direction out, int eave) {
        int wall=cz-4*s;
        var door=SPRUCE_DOOR.defaultBlockState().setValue(HORIZONTAL_FACING,out);
        // Two bays, a recessed door on the left and an open counter to the right.
        for(int x=-3;x<=3;x++) {
            for(int y=1;y<=4;y++) {
                put(cx+x,y,wall-s,AIR);
                put(cx+x,y,wall-2*s,AIR);
                Block b = y==4 ? STRIPPED_SPRUCE_LOG : x==-3 || x==-1 ? STONE_BRICKS
                        : x>=0 && x<=2 && y>1 ? GLASS : COBBLESTONE;
                put(cx+x,y,wall,b);
            }
            if(x>=0) {
                put(cx+x,1,wall-s,x==3 ? BARREL : BRICKS);
                put(cx+x,2,wall-s,x==0 ? POTTED_POPPY : x==2 ? POTTED_AZURE_BLUET : AIR);
            } else {
                put(cx+x,3,wall-s,SPRUCE_STAIRS.defaultBlockState().setValue(HORIZONTAL_FACING,out.getOpposite()));
            }
        }
        put(cx-2,1,wall,door);
        put(cx-2,2,wall,door.setValue(DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
        for(int x:new int[]{-3,-1}) {
            put(cx+x,1,wall-s,BRICKS);
            put(cx+x,2,wall-s,OAK_FENCE);
        }
        put(cx+3,2,wall-s,LANTERN);
        // A tall, narrow loft window and a shuttered railing over the entry.
        for(int x=-3;x<=3;x++) for(int y=5;y<eave;y++) {
            put(cx+x,y,wall-s,AIR);
            put(cx+x,y,wall,Math.abs(x)==1 ? STRIPPED_OAK_LOG :
                    x==0 && y<8 ? GLASS : DYED_TERRACOTTA.pick(DyeColor.WHITE));
        }
        for(int x=-1;x<=1;x++) {
            put(cx+x,5,wall-s,SPRUCE_PLANKS);
            put(cx+x,6,wall-s,SPRUCE_TRAPDOOR.defaultBlockState()
                    .setValue(OPEN,true).setValue(HORIZONTAL_FACING,out));
        }
        for(int y=1;y<=eave+4;y++)
            put(cx-3,y,cz-2*s,y%3==0 ? COBBLESTONE : STONE_BRICKS);
        for(int x=5;x<=8;x++) for(int d=-4;d<=3;d++) {
            int y=x<7 ? 4 : 3;
            put(cx+x,y,cz+d*s,d==-4 ? STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(HORIZONTAL_FACING,out.getOpposite()) : STONE_BRICKS.defaultBlockState());
        }
    }

    private void turret(int cx, int cz, int s) {
        int x = cx+5, z = cz-2*s;
        for (int a=-1;a<=1;a++) for (int b=-1;b<=1;b++) {
            floor(x+a,z+b,COBBLESTONE,true,16);
            for (int y=1;y<=12;y++) {
                boolean corner = a!=0 && b!=0;
                Block block = corner || y%4==0 ? style.frame : y==10 || y==11 ? GLASS : style.plaster;
                put(x+a,y,z+b,block);
            }
        }
        for (int y=13;y<=17;y++) {
            int span=(18-y)/2;
            for (int a=-span;a<=span;a++) for (int b=-span;b<=span;b++)
                put(x+a,y,z+b,y%2==0 ? style.boards : DARK_OAK_PLANKS);
        }
        put(x,18,z,OAK_FENCE);
        put(x,19,z,style.stripe);
    }

    private void workshop(int cx, int cz, int s) {
        for (int dx=5;dx<=8;dx++) for (int d=-3;d<=3;d++) {
            floor(cx+dx,cz+s*d,STONE_BRICKS,dx==8 && Math.abs(d)==3,6);
            if (dx==8 && Math.abs(d)==3)
                for (int y=1;y<=3;y++) put(cx+dx,y,cz+s*d,COBBLESTONE);
            put(cx+dx,dx<7 ? 4 : 3,cz+s*d,STONE_BRICK_SLAB);
        }
        put(cx+6,1,cz,CRAFTING_TABLE);
        put(cx+7,1,cz+s,FURNACE);
        put(cx+7,2,cz+s,LANTERN);
    }

    private void stall(int x, int s, Block color) {
        for (int dx = -2; dx <= 2; dx++) for (int d = 3; d <= 7; d++) {
            floor(x+dx, s*d, style.boards, Math.abs(dx)==2 && d%2==1, 6);
            if (Math.abs(dx)==2 && (d==3 || d==7))
                for (int y=1; y<=3; y++) put(x+dx,y,s*d,OAK_FENCE);
            if (d==4) put(x+dx,1,s*d,style.boards);
            put(x+dx,4,s*d,dx%2==0 ? color : WOOL.pick(DyeColor.WHITE));
        }
    }

    private void garden(int x, int s) { garden(x,s,3); }

    private void garden(int x, int s, int start) {
        for (int dx=-2; dx<=2; dx++) for (int d=start; d<start+10; d++) {
            floor(x+dx,s*d,style.boards, Math.abs(dx)==2 && d%4==0, 5);
            if (Math.abs(dx)==2 || d==start || d==start+9) {
                if(planned && water && d!=start)put(x+dx,1,s*d,OAK_FENCE);
                continue;
            }
            if (dx==0) { put(x,-1,s*d,style.boards); put(x,0,s*d,WATER); }
            else {
                put(x+dx,0,s*d,FARMLAND.defaultBlockState().setValue(MOISTURE,7));
                put(x+dx,1,s*d,WHEAT.defaultBlockState().setValue(AGE_7,7));
            }
        }
    }
}
