package com.goodpeach.worldgen;

import com.goodpeach.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Stamps camp.nbt onto the island. Runs after the island feature (this structure sits in the surface structures step,
 * the island in local modifications), so the terrain it stands on already exists.
 */
public class CampPiece extends StructurePiece {
    private static final int UNDER_FILL = 6;

    private final BlockPos origin;
    private final ResourceLocation templateId;
    private final Rotation rotation;

    public CampPiece(int depth, BoundingBox box, BlockPos origin, Rotation rotation, ResourceLocation templateId) {
        super(ModStructures.CAMP_PIECE.get(), depth, box);
        this.origin = origin;
        this.templateId = templateId;
        this.rotation = rotation;
    }

    public CampPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.CAMP_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
        this.templateId = ResourceLocation.parse(tag.getString("Template"));
        this.rotation = tag.contains("Rot") ? Rotation.valueOf(tag.getString("Rot")) : Rotation.NONE;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {        tag.putInt("OX", this.origin.getX());
        tag.putInt("OY", this.origin.getY());
        tag.putInt("OZ", this.origin.getZ());
        tag.putString("Template", this.templateId.toString());
        tag.putString("Rot", this.rotation.name());
    }

    /** The cardinal direction the camp was stamped with, exposed for probes and debugging. */
    public String rotationName() {
        return this.rotation.name();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos chunkOrigen) {
        StructureTemplate template = level.getLevel().getStructureManager().get(this.templateId).orElse(null);
        if (template == null) {
            return;
        }
        // Clip the paste to the box of the chunk currently being generated, like vanilla TemplateStructurePiece does;
        // writing outside the WorldGenRegion write radius would silently drop blocks.
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(this.rotation)
                .setMirror(Mirror.NONE);
        settings.setBoundingBox(box);

        // Rotating around the default pivot (0,0,0) maps local coordinates onto negative offsets, which would push the
        // camp out of this piece's box and get it clipped away. Shifting the paste origin first keeps the rotated
        // footprint inside [origin, origin + size), which is what the bounding box in CampStructure already covers.
        Vec3i size = template.getSize();
        BlockPos pasteOrigin = StructureTemplate.getZeroPositionWithTransform(
                this.origin, Mirror.NONE, this.rotation, size.getX(), size.getZ());
        template.placeInWorld(level, pasteOrigin, this.origin, settings, random, 2);

        // A camp on slightly uneven ground would otherwise hang in the air on one side: prop every column up with dirt
        // until it meets the terrain again. The quarter turns swap the footprint extents.
        boolean swapped = this.rotation == Rotation.CLOCKWISE_90 || this.rotation == Rotation.COUNTERCLOCKWISE_90;
        int sizeX = swapped ? size.getZ() : size.getX();
        int sizeZ = swapped ? size.getX() : size.getZ();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < sizeX; dx++) {
            for (int dz = 0; dz < sizeZ; dz++) {
                for (int down = 1; down <= UNDER_FILL; down++) {
                    pos.set(this.origin.getX() + dx, this.origin.getY() - down, this.origin.getZ() + dz);
                    if (!box.isInside(pos)) {
                        break;
                    }
                    if (!level.getBlockState(pos).isAir()) {
                        break;
                    }
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                }
            }
        }
    }
}
