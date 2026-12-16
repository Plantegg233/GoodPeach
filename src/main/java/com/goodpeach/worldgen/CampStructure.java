package com.goodpeach.worldgen;

import com.goodpeach.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Optional;

/**
 * A rare little camp that only shows up on Peach Colony islands.
 * <p>
 * The site is chosen from the island geometry itself (the same {@link PeachColonyWorldgen} functions that lay down the
 * terrain), so the structure never ends up in the water around an island: it is only generated when the whole footprint
 * is comfortably inland, away from the pond, and reasonably flat. The template is then stamped down by
 * {@link CampPiece} after the island blocks have been written, facing one of the four cardinal directions.
 */
public class CampStructure extends Structure {
    public static final MapCodec<CampStructure> CODEC = simpleCodec(CampStructure::new);
    public static final ResourceLocation TEMPLATE_ID = ResourceLocation.fromNamespaceAndPath("goodpeach", "camp");

    /** Footprint of camp.nbt, in blocks, before rotation. */
    private static final int SIZE_X = 6;
    private static final int SIZE_Z = 7;
    /** How many blocks the footprint may deviate from its lowest to its highest column. */
    private static final int MAX_RELIEF = 6;
    /** Camp sites stay well inside the coastline. */
    private static final float MAX_SITE_T = 0.95F;
    private static final float MAX_EDGE_T = 0.98F;

    public CampStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        RandomSource random = context.random();
        long seed = context.seed();
        PeachColonyWorldgen.setSeed(seed);

        // The camp faces a random direction; the footprint swaps its x and z extents for the two quarter turns.
        Rotation rotation = Rotation.getRandom(random);
        boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        int sizeX = swapped ? SIZE_Z : SIZE_X;
        int sizeZ = swapped ? SIZE_X : SIZE_Z;

        int centerX = chunkPos.getMinBlockX() + random.nextInt(16);
        int centerZ = chunkPos.getMinBlockZ() + random.nextInt(16);
        PeachColonyWorldgen.Island island = PeachColonyWorldgen.islandAt(centerX, centerZ);
        if (island == null) {
            return Optional.empty();
        }
        if (PeachColonyWorldgen.radial(island, centerX, centerZ) > MAX_SITE_T) {
            return Optional.empty();
        }
        if (PeachColonyWorldgen.colonyOrNull(centerX, centerZ) == null) {
            return Optional.empty();
        }

        int minX = centerX - sizeX / 2;
        int minZ = centerZ - sizeZ / 2;
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int x = minX; x < minX + sizeX; x++) {
            for (int z = minZ; z < minZ + sizeZ; z++) {
                float t = PeachColonyWorldgen.radial(island, x, z);
                if (t > MAX_EDGE_T) {
                    return Optional.empty();
                }
                if (island.hasLake && PeachColonyWorldgen.lakeRadial(island, x, z) < 1.35F) {
                    return Optional.empty();
                }
                int top = PeachColonyIslandFeature.surfaceTopAt(x, z, island, t);
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);
            }
        }
        if (highest - lowest > MAX_RELIEF) {
            return Optional.empty();
        }

        // The camp's own ground layer replaces the highest terrain block of the footprint, so nothing is buried.
        BlockPos origin = new BlockPos(minX, highest, minZ);
        BoundingBox box = new BoundingBox(origin.getX(), origin.getY() - MAX_RELIEF, origin.getZ(),
                origin.getX() + sizeX - 1, origin.getY() + 8, origin.getZ() + sizeZ - 1);
        return Optional.of(new GenerationStub(origin,
                builder -> builder.addPiece(new CampPiece(0, box, origin, rotation, TEMPLATE_ID))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CAMP.get();
    }
}
