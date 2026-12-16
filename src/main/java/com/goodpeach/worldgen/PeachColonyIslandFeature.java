package com.goodpeach.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays down one slice of a Peach Colony island per chunk.
 * <p>
 * The island is described entirely by {@link PeachColonyWorldgen}, which is also what decides where the colony biome
 * is. Because every column is computed from the world seed and the column coordinates, a chunk always produces the
 * same slice no matter in which order chunks are generated: the island can never be cut in half by a chunk border.
 */
public class PeachColonyIslandFeature extends Feature<NoneFeatureConfiguration> {
    private static final int SEA_LEVEL = 63;
    /** Y of the highest point of the flat island body; the rolling hills are added on top of this. */
    private static final int SURFACE_Y = 64;
    /** Hill amplitude, in blocks, at the centre of the island. */
    private static final float HILL_SCALE = 5.0F;
    private static final int ORE_TOP_MARGIN = 5;
    /** How much deeper the island body gets towards its centre, on top of the bowl depth. */
    private static final int DOME_DEPTH = 6;
    /** How far the shallow sand shelf outside the coastline drops before it meets the ocean floor. */
    private static final int SHELF_DROP = 4;
    /** Y of the water surface of the ponds. */
    private static final int LAKE_LEVEL = SURFACE_Y;
    /** Width of the sandy/gravelly rim that blends a pond into the grass, relative to the pond radius. */
    private static final float LAKE_RIM = 0.13F;
    /** Width of the sloped beach between a pond and the surrounding ground, in blocks. */
    private static final float RIM_WIDTH = 3.0F;

    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState SAND = Blocks.SAND.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState CLAY = Blocks.CLAY.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public PeachColonyIslandFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int chunkMinX = origin.getX() & ~15;
        int chunkMinZ = origin.getZ() & ~15;
        long seed = level.getSeed();
        PeachColonyWorldgen.setSeed(seed);

        List<int[]> columns = new ArrayList<>();
        boolean placed = false;

        int reach = PeachColonyWorldgen.MAX_RADIUS * 2;
        int minCellX = Math.floorDiv(chunkMinX - reach, PeachColonyWorldgen.CELL_SIZE);
        int maxCellX = Math.floorDiv(chunkMinX + 15 + reach, PeachColonyWorldgen.CELL_SIZE);
        int minCellZ = Math.floorDiv(chunkMinZ - reach, PeachColonyWorldgen.CELL_SIZE);
        int maxCellZ = Math.floorDiv(chunkMinZ + 15 + reach, PeachColonyWorldgen.CELL_SIZE);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                PeachColonyWorldgen.Island island = PeachColonyWorldgen.island(seed, cellX, cellZ);
                if (island.centerX + island.maxReach < chunkMinX || island.centerX - island.maxReach > chunkMinX + 15
                        || island.centerZ + island.maxReach < chunkMinZ
                        || island.centerZ - island.maxReach > chunkMinZ + 15) {
                    continue;
                }
                for (int x = chunkMinX; x < chunkMinX + 16; x++) {
                    for (int z = chunkMinZ; z < chunkMinZ + 16; z++) {
                        float t = PeachColonyWorldgen.radial(island, x, z);
                        if (t > 1.0F + PeachColonyWorldgen.APRON) {
                            continue;
                        }
                        this.buildColumn(level, island, x, z, t, columns);
                        placed = true;
                    }
                }
            }
        }
        if (!columns.isEmpty()) {
            this.placeVeins(level, context.random(), columns);
        }
        return placed;
    }

    /**
     * Writes a single column: land above the water line, a rounded underwater body underneath, and a shallow sand
     * shelf around the coast. Columns inside a pond are handed to {@link #buildPondColumn}.
     */
    private void buildColumn(WorldGenLevel level, PeachColonyWorldgen.Island island, int x, int z, float t,
                             List<int[]> columns) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean land = t <= 1.0F;
        int landTop = land ? surfaceTopAt(x, z, island, t) : 0;

        if (land && island.hasLake && t < 0.9F) {
            float lakeT = PeachColonyWorldgen.lakeRadial(island, x, z);
            if (lakeT < 1.0F) {
                this.buildPondColumn(level, island, x, z, lakeT, landTop);
                return;
            }
            // Only the rim ring itself is handled here; columns just outside it fall through to the normal land
            // column instead of being skipped. A skipped column left a one-block gap in the bank and the sand on
            // either side of that gap dropped out of the world.
            if (lakeT < 1.0F + RIM_WIDTH / island.lakeRadius && this.buildPondRim(level, island, x, z, lakeT, landTop)) {
                return;
            }
        }

        int top;
        int bottom;
        boolean beach = land && t > 0.93F;

        if (land) {
            top = landTop;
            bottom = SEA_LEVEL - island.bowlDepth - Math.round(DOME_DEPTH * (1.0F - t * t));
        } else {
            float progress = (t - 1.0F) / PeachColonyWorldgen.APRON;
            // The shelf starts one block under the water line, otherwise its first ring is a solid block sitting in the
            // water surface and reads as a ledge poking out of the sea.
            top = SEA_LEVEL - 1 - Math.round(progress * SHELF_DROP);
            // The bottom continues the island bowl without a step, and the cap is only allowed to descend while at
            // least three solid blocks remain underneath -- a thinner column simply stops descending.
            bottom = SEA_LEVEL - island.bowlDepth;
            top = Math.max(top, bottom + 2);
        }

        for (int y = bottom; y <= top; y++) {
            BlockState state;
            if (y == top) {
                state = beach || !land ? edgeTop(x, top, z, island) : GRASS;
            } else if (beach || !land) {
                // Never let a gravity block sit on the very bottom of the column: that block can hang over water and
                // would drop the whole stack out of the shelf, leaving a one-column hole.
                state = y >= top - 4 && y > bottom ? edgeFiller(x, y, z, island) : STONE;
            } else if (y >= top - 4) {
                state = DIRT;
            } else {
                state = STONE;
            }
            this.setBlock(level, pos.set(x, y, z), state);
        }

        if (land && top - ORE_TOP_MARGIN > bottom + 1) {
            columns.add(new int[]{x, z, top, bottom});
        }
    }

    /**
     * The block that caps a beach or the shallow shelf: sand, gravel, coarse dirt and bare stone in a patchy mix, so
     * the coast is not a uniform ribbon of sand.
     */
    private static BlockState edgeTop(int x, int y, int z, PeachColonyWorldgen.Island island) {
        float coralPick = hashedValue(x * 13 + 1, z * 17 - 4, island.coast1 + 2.3F);
        // Coral is the rarest thing on the coast: a handful of blocks per island, dead above the water line and
        // alive below it.
        if (coralPick > 0.88F) {
            return coral(x, z, island, y >= SEA_LEVEL);
        }
        float pick = hashedValue(x * 7 + 3, z * 11 + 5, island.coast2 + 0.7F);
        if (pick < -0.62F) {
            return STONE;
        }
        if (pick < -0.22F) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }
        if (pick < 0.28F) {
            return GRAVEL;
        }
        return SAND;
    }

    private static BlockState coral(int x, int z, PeachColonyWorldgen.Island island, boolean dead) {
        // Only brain and bubble coral: the fire coral was dropped because it read as "lava" next to the pastel shore.
        boolean brain = hashedValue(x * 23 - 5, z * 29 + 7, island.coast3 + 4.1F) < 0.0F;
        if (dead) {
            return brain ? Blocks.DEAD_BRAIN_CORAL_BLOCK.defaultBlockState()
                    : Blocks.DEAD_BUBBLE_CORAL_BLOCK.defaultBlockState();
        }
        return brain ? Blocks.BRAIN_CORAL_BLOCK.defaultBlockState()
                : Blocks.BUBBLE_CORAL_BLOCK.defaultBlockState();
    }

    /**
     * The filler under a beach or shelf column. Never sand: sand is only ever the top block, always resting on solid
     * ground, so nothing collapses when the chunk starts ticking.
     */
    private static BlockState edgeFiller(int x, int y, int z, PeachColonyWorldgen.Island island) {
        float pick = hashedValue(x * 5 + y * 13, z * 3 - y * 7, island.coast3 + 1.9F);
        if (pick < -0.55F) {
            return GRAVEL;
        }
        if (pick < 0.0F) {
            return STONE;
        }
        return DIRT;
    }

    /**
     * A pond column: the terrain is flattened down to the pond surface, the depression is filled with water and a bed
     * of mixed sand, gravel, clay and andesite, and the surrounding hills are cleared so no dirt hangs over the water.
     */
    private void buildPondColumn(WorldGenLevel level, PeachColonyWorldgen.Island island, int x, int z, float lakeT, int landTop) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int surface = island.lakeLevel;
        int depth = Math.max(1, Mth.ceil(island.lakeDepth * (1.0F - lakeT * lakeT)));
        int bottom = SEA_LEVEL - island.bowlDepth - DOME_DEPTH;
        int bed = Math.max(surface - depth, bottom + 3);
        int naturalTop = landTop;

        for (int y = Math.max(bottom, bed - 3); y <= Math.max(Math.max(bed, surface), naturalTop + 1); y++) {
            BlockState state;
            if (y > surface) {
                state = AIR;
            } else if (y > bed) {
                state = WATER;
            } else if (y == bed) {
                state = lakeBed(x, z, island);
            } else if (y >= bed - 2) {
                state = lakeBedUnder(x, y, z, island);
            } else {
                state = STONE;
            }
            this.setBlock(level, pos.set(x, y, z), state);
        }
        for (int y = bottom; y < Math.max(bottom, bed - 3); y++) {
            this.setBlock(level, pos.set(x, y, z), STONE);
        }
    }

    /**
     * The ragged band of sand and gravel around a pond: it follows the noisy pond shoreline so the water never meets
     * the grass as a perfect circle.
     */
    private boolean buildPondRim(WorldGenLevel level, PeachColonyWorldgen.Island island, int x, int z, float lakeT, int landTop) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean sandy = hashedValue(z, x, island.lakePhase2) > 0.0F;
        int surface = island.lakeLevel;
        // Blend from the water surface up to the surrounding ground over RIM_WIDTH blocks so the bank is a slope
        // instead of a wall, and add a little noise so the beach line is not a perfect contour.
        float dist = Math.max(0.0F, (lakeT - 1.0F) * island.lakeRadius);
        float blend = Mth.clamp(dist / RIM_WIDTH, 0.0F, 1.0F);
        blend = blend * blend * (3.0F - 2.0F * blend);
        int wobble = Mth.floor(hashedValue(x, z, island.lakePhase1) * 0.8F);
        int top = Math.max(surface, Mth.floor(Mth.lerp(blend, (float) surface, (float) landTop)) + wobble);
        int bottom = SEA_LEVEL - island.bowlDepth - DOME_DEPTH;
        for (int y = bottom; y <= top; y++) {
            BlockState state;
            if (y == top) {
                // The rim is a two-block skin of sand or gravel on top of solid stone: a whole column of gravity blocks
                // would collapse into the pond and punch a hole in the bank.
                state = sandy ? SAND : GRAVEL;
            } else if (y > top - 2 && y > bottom) {
                state = sandy ? GRAVEL : STONE;
            } else {
                state = STONE;
            }
            this.setBlock(level, pos.set(x, y, z), state);
        }
        return true;
    }

    /** Mixed pond bed: mostly sand, with patches of gravel, clay and andesite so it does not read as a flat pit. */
    private static BlockState lakeBed(int x, int z, PeachColonyWorldgen.Island island) {
        float pick = hashedValue(x * 3 + 1, z * 5 + 2, island.lakePhase1 + island.lakePhase2);
        if (pick < -0.45F) {
            return CLAY;
        }
        if (pick < -0.1F) {
            return GRAVEL;
        }
        if (pick > 0.65F) {
            return ANDESITE;
        }
        return SAND;
    }

    /** Layers just below the pond bed, so the water does not sit on a knife edge of stone. */
    private static BlockState lakeBedUnder(int x, int y, int z, PeachColonyWorldgen.Island island) {
        float pick = hashedValue(x + y * 31, z - y * 17, island.lakePhase2);
        if (pick < -0.3F) {
            return CLAY;
        }
        if (pick < 0.1F) {
            return GRAVEL;
        }
        return SAND;
    }

    /** Height of the highest terrain block of a land column, before any pond is carved. */
    public static int surfaceTopAt(int x, int z, PeachColonyWorldgen.Island island, float t) {
        float shore = Mth.clamp((1.0F - t) / 0.22F, 0.0F, 1.0F);
        float bump = hills(x, z, island) * 0.5F + 0.5F;
        return Math.max(SEA_LEVEL + 1, SURFACE_Y + Math.round(bump * HILL_SCALE * shore));
    }

    /**
     * Natural-looking bumps: three octaves of lattice value noise in [-1, 1], faded out towards the coastline so the
     * shore stays at sea level and only the island interior rises.
     */
    private static float hills(int x, int z, PeachColonyWorldgen.Island island) {
        float salt = island.coast1;
        float broad = valueNoise(x, z, 22.0F, salt + 7.7F);
        float coarse = valueNoise(x, z, 9.0F, salt);
        float fine = valueNoise(x, z, 4.0F, salt + 3.1F);
        return broad * 0.35F + coarse * 0.45F + fine * 0.20F;
    }

    private static float valueNoise(int x, int z, float cell, float salt) {
        float fx = x / cell;
        float fz = z / cell;
        int x0 = Mth.floor(fx);
        int z0 = Mth.floor(fz);
        float tx = fx - x0;
        float tz = fz - z0;
        tx = tx * tx * (3.0F - 2.0F * tx);
        tz = tz * tz * (3.0F - 2.0F * tz);
        float n00 = hashedValue(x0, z0, salt);
        float n10 = hashedValue(x0 + 1, z0, salt);
        float n01 = hashedValue(x0, z0 + 1, salt);
        float n11 = hashedValue(x0 + 1, z0 + 1, salt);
        return Mth.lerp(tz, Mth.lerp(tx, n00, n10), Mth.lerp(tx, n01, n11));
    }

    private static float hashedValue(int x, int z, float salt) {
        int h = x * 374761393 + z * 668265263 + Math.round(salt * 1000.0F);
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7FFFFFFF) / (float) 0x7FFFFFFF * 2.0F - 1.0F;
    }

    /**
     * Places a handful of ore veins inside the stone part of the island slice that belongs to the current chunk.
     * <p>
     * The ores are generated here instead of through biome feature lists because the island is only written while
     * this feature runs, and a separate placed feature cannot be guaranteed to run afterwards.
     */
    private void placeVeins(WorldGenLevel level, RandomSource random, List<int[]> columns) {
        this.spawnVeins(level, random, columns, Blocks.COAL_ORE, 6, 12);
        this.spawnVeins(level, random, columns, Blocks.IRON_ORE, 2, 6);
        if (random.nextInt(8) == 0) {
            this.spawnVeins(level, random, columns, Blocks.DIAMOND_ORE, 1, 3);
        }
    }

    /**
     * Writes a single small vein as a blob of ore blocks that only replaces stone, so nothing ever leaks into the
     * water around the island.
     */
    private void spawnVeins(WorldGenLevel level, RandomSource random, List<int[]> columns,
                            net.minecraft.world.level.block.Block ore, int veins, int size) {
        int[] firstColumn = columns.get(0);
        int chunkMinX = firstColumn[0] & ~15;
        int chunkMinZ = firstColumn[1] & ~15;
        BlockState oreState = ore.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int vein = 0; vein < veins; vein++) {
            int[] column = columns.get(random.nextInt(columns.size()));
            int minY = column[3] + 1;
            int maxY = column[2] - ORE_TOP_MARGIN - 1;
            if (maxY <= minY) {
                continue;
            }
            int centerX = column[0];
            int centerY = minY + random.nextInt(maxY - minY + 1);
            int centerZ = column[1];
            for (int block = 0; block < size; block++) {
                int x = centerX + random.nextInt(5) - 2;
                int y = centerY + random.nextInt(3) - 1;
                int z = centerZ + random.nextInt(5) - 2;
                if (x < chunkMinX || x > chunkMinX + 15 || z < chunkMinZ || z > chunkMinZ + 15) {
                    continue;
                }
                if (y <= column[3] || y >= column[2] - ORE_TOP_MARGIN) {
                    continue;
                }
                pos.set(x, y, z);
                if (level.getBlockState(pos).is(Blocks.STONE)) {
                    this.setBlock(level, pos, oreState);
                }
            }
        }
    }
}
