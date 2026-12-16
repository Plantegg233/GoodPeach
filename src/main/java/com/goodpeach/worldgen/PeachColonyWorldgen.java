package com.goodpeach.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Geometry of the "Peach Colony" islands.
 * <p>
 * Everything is derived from the world seed alone: a 512x512 grid of cells, at most one island per cell. The same
 * functions are used for placing blocks and for deciding where the colony biome is, which keeps the biome hugging the
 * island instead of covering a whole climate band.
 */
public final class PeachColonyWorldgen {
    public static final String BIOME_PATH = "peach_colony";
    public static final ResourceKey<Biome> PEACH_COLONY =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("goodpeach", BIOME_PATH));

    /** Side length of the grid that holds at most one island per cell. */
    public static final int CELL_SIZE = 768;
    /** How far an island centre may wander away from the cell centre. */
    public static final int CELL_JITTER = 40;
    public static final int MIN_RADIUS = 26;
    public static final int MAX_RADIUS = 92;
    /** Vanilla sea level of the overworld. */
    public static final int SEA_LEVEL = 63;
    /** How far the colony biome reaches past the coastline, as a fraction of the island radius. */
    public static final float BIOME_MARGIN = 0.16F;
    /** Extra blocks of biome margin so the underwater shelf is never cut off by a biome border. */
    public static final float BIOME_MARGIN_PAD = 5.0F;
    /** Width of the submerged shelf around the island, as a fraction of the island radius. */
    public static final float APRON = 0.16F;

    // Vanilla deep lukewarm ocean, as produced by OverworldBiomeBuilder: temperature slice 3 with deep continentalness.
    private static final float WARM_MIN = 0.2F;
    private static final float WARM_MAX = 0.55F;
    private static final float DEEP_MIN = -1.05F;
    private static final float DEEP_MAX = -0.455F;

    private static final Map<Long, Island> ISLANDS = new ConcurrentHashMap<>();
    private static volatile long seed;
    private static volatile boolean seeded;
    private static volatile Holder<Biome> colonyHolder;

    private PeachColonyWorldgen() {
    }

    /** Called once the overworld exists, so biome lookups already know the seed. */
    public static void setSeed(long value) {
        if (seeded && seed == value) {
            return;
        }
        seed = value;
        seeded = true;
        ISLANDS.clear();
    }

    public static boolean hasSeed() {
        return seeded;
    }

    public static long seedOrZero() {
        return seeded ? seed : 0L;
    }

    /** The colony handler if this column is inside an island (plus a small margin), otherwise {@code null}. */
    public static Holder<Biome> colonyOrNull(int blockX, int blockZ) {
        if (!seeded) {
            return null;
        }
        int cellX = Math.floorDiv(blockX, CELL_SIZE);
        int cellZ = Math.floorDiv(blockZ, CELL_SIZE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Island island = island(seed, cellX + dx, cellZ + dz);
                if (!island.mayReach(blockX, blockZ)) {
                    continue;
                }
                float t = radial(island, blockX, blockZ);
                float pastCoast = (t - 1.0F) * Math.min(island.radiusX, island.radiusZ);
                float margin = BIOME_MARGIN * Math.min(island.radiusX, island.radiusZ) + BIOME_MARGIN_PAD;
                if (pastCoast > margin) {
                    continue;
                }
                if (!isWarmDeepOcean(island)) {
                    continue;
                }

                Holder<Biome> holder = colonyHolder();
                if (holder != null) {
                    return holder;
                }
            }
        }
        return null;
    }

    /** The island that owns this land column, or {@code null} when the column is not on island land. */
    public static Island islandAt(int blockX, int blockZ) {
        if (!seeded) {
            return null;
        }
        int cellX = Math.floorDiv(blockX, CELL_SIZE);
        int cellZ = Math.floorDiv(blockZ, CELL_SIZE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Island island = island(seed, cellX + dx, cellZ + dz);
                if (island.mayReach(blockX, blockZ) && radial(island, blockX, blockZ) <= 1.0F) {
                    return island;
                }
            }
        }
        return null;
    }

    /** The island of the given cell, memoised because biome lookups hit the same handful of cells constantly. */
    public static Island island(long worldSeed, int cellX, int cellZ) {
        long key = ((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
        Island cached = ISLANDS.get(key);
        if (cached != null) {
            return cached;
        }
        Island built = build(worldSeed, cellX, cellZ);
        Island previous = ISLANDS.putIfAbsent(key, built);
        return previous != null ? previous : built;
    }

    private static Island build(long worldSeed, int cellX, int cellZ) {
        RandomSource random = RandomSource.create(Mth.getSeed(cellX, 0, cellZ) ^ worldSeed);
        float centerX = cellX * CELL_SIZE + CELL_SIZE * 0.5F
                + random.nextInt(CELL_JITTER * 2 + 1) - CELL_JITTER;
        float centerZ = cellZ * CELL_SIZE + CELL_SIZE * 0.5F
                + random.nextInt(CELL_JITTER * 2 + 1) - CELL_JITTER;
        float radius = MIN_RADIUS + random.nextFloat() * (MAX_RADIUS - MIN_RADIUS);
        float radiusX = radius * (0.92F + random.nextFloat() * 0.16F);
        float radiusZ = radius * (0.92F + random.nextFloat() * 0.16F);

        float coast1 = random.nextFloat() * Mth.TWO_PI;
        float coast2 = random.nextFloat() * Mth.TWO_PI;
        float coast3 = random.nextFloat() * Mth.TWO_PI;

        // A quarter of the islands keep a lake; its shoreline is noise-driven like the coast.
        boolean hasLake = random.nextFloat() < 0.25F;
        float lakeX = centerX + (random.nextFloat() - 0.5F) * radiusX * 0.8F;
        float lakeZ = centerZ + (random.nextFloat() - 0.5F) * radiusZ * 0.8F;
        float lakeRadius = 6.0F + random.nextFloat() * 6.0F;
        int lakeDepth = 3 + random.nextInt(3);
        float lakePhase1 = random.nextFloat() * Mth.TWO_PI;
        float lakePhase2 = random.nextFloat() * Mth.TWO_PI;

        // The submerged part is a bowl: 4 to 7 blocks of island below sea level at the centre, thinning to nothing.
        int bowlDepth = 4 + random.nextInt(4);
        float maxReach = Math.max(radiusX, radiusZ) * 1.32F + 2.0F;

        Island island = new Island(centerX, centerZ, radiusX, radiusZ, coast1, coast2, coast3,
                hasLake, lakeX, lakeZ, lakeRadius, lakeDepth, lakePhase1, lakePhase2, bowlDepth, maxReach);
        if (hasLake) {
            // The pond surface sits one block above the lowest ground on its own shoreline: a fixed Y=64 cut holes into
            // hillsides, so the rim is measured from the terrain instead.
            int lowest = Integer.MAX_VALUE;
            for (int i = 0; i < 24; i++) {
                float angle = (float) (i * Math.PI * 2.0D / 24.0D);
                float px = lakeX + (float) Math.cos(angle) * lakeRadius * 1.05F;
                float pz = lakeZ + (float) Math.sin(angle) * lakeRadius * 1.05F;
                float lt = radial(island, px, pz);
                lowest = Math.min(lowest, PeachColonyIslandFeature.surfaceTopAt(
                        Mth.floor(px), Mth.floor(pz), island, lt));
            }
            island.lakeLevel = Mth.clamp(lowest, 65, 70);
        }
        return island;
    }

    /**
     * Normalised radius of a column: 0 at the island centre, 1 exactly on the coastline. The coastline is an ellipse
     * perturbed by a few sine harmonics, which gives peninsulas and bays instead of a perfect ellipse.
     */
    public static float radial(Island island, float x, float z) {
        float dx = (x - island.centerX) / island.radiusX;
        float dz = (z - island.centerZ) / island.radiusZ;
        float length = Mth.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4F) {
            return 0.0F;
        }
        float theta = (float) Math.atan2(dz, dx);
        float coast = 1.0F
                + 0.115F * Mth.sin(theta * 3.0F + island.coast1)
                + 0.070F * Mth.sin(theta * 7.0F + island.coast2)
                + 0.040F * Mth.sin(theta * 11.0F + island.coast3)
                + 0.018F * Mth.sin(theta * 17.0F + island.coast1 * 1.7F + 1.1F);
        return length / coast;
    }

    /** Normalised distance to the lake centre, 1 on the lake shore. */
    public static float lakeRadial(Island island, float x, float z) {
        float dx = x - island.lakeX;
        float dz = z - island.lakeZ;
        float distance = Mth.sqrt(dx * dx + dz * dz);
        if (distance < 1.0E-4F) {
            return 0.0F;
        }
        float theta = (float) Math.atan2(dz, dx);
        float shape = 1.0F
                + 0.22F * Mth.sin(theta * 3.0F + island.lakePhase1)
                + 0.13F * Mth.sin(theta * 5.0F + island.lakePhase2)
                + 0.07F * Mth.sin(theta * 9.0F + island.lakePhase1 + island.lakePhase2);
        return distance / (island.lakeRadius * shape);
    }

    public static boolean isLand(float t) {
        return t <= 1.0F;
    }

    /** Sea floor depth of the bowl at the given normalised radius. */
    public static int bottomY(Island island, float t) {
        double shape = 1.0D - (double) t * (double) t;
        return (int) Math.round(63.0D - island.bowlDepth * shape);
    }

    public static boolean isWarmDeepOcean(Island island) {
        Boolean cached = island.warm;
        if (cached != null) {
            return cached;
        }
        MinecraftServer server = server();
        if (server == null) {
            return false;
        }
        try {
            ServerLevel overworld = server.overworld();
            if (overworld == null) {
                return false;
            }
            Climate.Sampler sampler = overworld.getChunkSource().randomState().sampler();
            // Sample the whole footprint, not just the centre: a cell that straddles the edge of the warm deep ocean
            // would otherwise produce a half island, because the biome can only follow the climate inside it.
            int reach = Mth.floor(island.maxReach * 0.92F);
            int cx = Mth.floor(island.centerX);
            int cz = Mth.floor(island.centerZ);
            boolean warm = isWarmDeepOceanAt(sampler, cx, cz)
                    && isWarmDeepOceanAt(sampler, cx + reach, cz)
                    && isWarmDeepOceanAt(sampler, cx - reach, cz)
                    && isWarmDeepOceanAt(sampler, cx, cz + reach)
                    && isWarmDeepOceanAt(sampler, cx, cz - reach);
            island.warm = warm;
            return warm;
        } catch (RuntimeException notReadyYet) {
            // The noise router is not built yet (very early world creation); simply answer "no" and try again later.
            return false;
        }
    }

    private static boolean isWarmDeepOceanAt(Climate.Sampler sampler, int blockX, int blockZ) {
        Climate.TargetPoint point = sampler.sample(
                QuartPos.fromBlock(blockX), QuartPos.fromBlock(64), QuartPos.fromBlock(blockZ));
        float temperature = Climate.unquantizeCoord(point.temperature());
        float continentalness = Climate.unquantizeCoord(point.continentalness());
        return temperature >= WARM_MIN && temperature < WARM_MAX
                && continentalness >= DEEP_MIN && continentalness < DEEP_MAX;
    }

    public static Holder<Biome> colonyHolder() {
        Holder<Biome> holder = colonyHolder;
        if (holder != null) {
            return holder;
        }
        MinecraftServer server = server();
        if (server == null) {
            return null;
        }
        holder = server.registryAccess().lookupOrThrow(Registries.BIOME).get(PEACH_COLONY).orElse(null);
        if (holder != null) {
            colonyHolder = holder;
        }
        return holder;
    }

    private static MinecraftServer server() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    public static final class Island {
        public final float centerX;
        public final float centerZ;
        public final float radiusX;
        public final float radiusZ;
        public final float coast1;
        public final float coast2;
        public final float coast3;
        public final boolean hasLake;
        public final float lakeX;
        public final float lakeZ;
        public final float lakeRadius;
        public final int lakeDepth;
        public final float lakePhase1;
        public final float lakePhase2;
        public final int bowlDepth;
        public final float maxReach;
        /** Surface height of this island's pond; 64 (= sea level + 1) when it has none. */
        public int lakeLevel = 64;
        volatile Boolean warm;

        Island(float centerX, float centerZ, float radiusX, float radiusZ, float coast1, float coast2, float coast3,
               boolean hasLake, float lakeX, float lakeZ, float lakeRadius, int lakeDepth, float lakePhase1,
               float lakePhase2, int bowlDepth, float maxReach) {
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.radiusX = radiusX;
            this.radiusZ = radiusZ;
            this.coast1 = coast1;
            this.coast2 = coast2;
            this.coast3 = coast3;
            this.hasLake = hasLake;
            this.lakeX = lakeX;
            this.lakeZ = lakeZ;
            this.lakeRadius = lakeRadius;
            this.lakeDepth = lakeDepth;
            this.lakePhase1 = lakePhase1;
            this.lakePhase2 = lakePhase2;
            this.bowlDepth = bowlDepth;
            this.maxReach = maxReach;
        }

        public boolean mayReach(int x, int z) {
            return x >= centerX - maxReach && x <= centerX + maxReach
                    && z >= centerZ - maxReach && z <= centerZ + maxReach;
        }
    }
}
