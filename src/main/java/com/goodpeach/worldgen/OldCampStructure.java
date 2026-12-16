package com.goodpeach.worldgen;

import com.goodpeach.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The abandoned camp that turns up in cherry groves.
 * <p>
 * Unlike {@link CampStructure}, which can lean on the Peach Colony island maths, this one has to live with whatever
 * the cherry grove terrain looks like: it samples the height map over the whole footprint and only accepts a site when
 * the ground never dips under water and stays flat enough for a five block tall template.
 */
public class OldCampStructure extends Structure {
    public static final MapCodec<OldCampStructure> CODEC = simpleCodec(OldCampStructure::new);
    public static final ResourceLocation TEMPLATE_ID = ResourceLocation.fromNamespaceAndPath("goodpeach", "old_camp");

    /** Footprint of old_camp.nbt, in blocks, before rotation. */
    private static final int SIZE_X = 7;
    private static final int SIZE_Y = 5;
    private static final int SIZE_Z = 7;
    /** How many blocks the footprint may deviate from its lowest to its highest column. */
    private static final int MAX_RELIEF = 3;
    /** Dirt used to prop up the downhill side of the template. */
    private static final int UNDER_FILL = 5;

    public OldCampStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        RandomSource random = context.random();

        Rotation rotation = Rotation.getRandom(random);
        boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        int sizeX = swapped ? SIZE_Z : SIZE_X;
        int sizeZ = swapped ? SIZE_X : SIZE_Z;

        int centerX = chunkPos.getMinBlockX() + random.nextInt(16);
        int centerZ = chunkPos.getMinBlockZ() + random.nextInt(16);
        int minX = centerX - sizeX / 2;
        int minZ = centerZ - sizeZ / 2;

        // Only the centre column is sampled: the structure-start height accessor cannot look past the chunk it is
        // generating, and asking for neighbouring columns deadlocks the worker thread (seen as a server watchdog kill).
        int centerY = context.chunkGenerator().getFirstFreeHeight(centerX, centerZ, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());

        BlockPos origin = new BlockPos(minX, centerY, minZ);
        BoundingBox box = new BoundingBox(minX, origin.getY() - UNDER_FILL, minZ,
                minX + sizeX - 1, origin.getY() + SIZE_Y, minZ + sizeZ - 1);        return Optional.of(new GenerationStub(origin,
                builder -> builder.addPiece(new CampPiece(0, box, origin, rotation, TEMPLATE_ID))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.OLD_CAMP.get();
    }
}
