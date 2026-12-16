package com.goodpeach.registry;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.worldgen.CampPiece;
import com.goodpeach.worldgen.CampStructure;
import com.goodpeach.worldgen.OldCampStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Structure types and their pieces. */
public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, GoodPeachMod.MODID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, GoodPeachMod.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<CampStructure>> CAMP =
            STRUCTURE_TYPES.register("camp", () -> () -> CampStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAMP_PIECE =
            STRUCTURE_PIECE_TYPES.register("camp", () -> CampPiece::new);
    public static final DeferredHolder<StructureType<?>, StructureType<OldCampStructure>> OLD_CAMP =
            STRUCTURE_TYPES.register("old_camp", () -> () -> OldCampStructure.CODEC);

    private ModStructures() {
    }
}
