package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.world.SanctumPiece;
import dev.legendgear.world.SanctumStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, LegendGear.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, LegendGear.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<SanctumStructure>> SANCTUM =
            TYPES.register("sanctum", () -> () -> SanctumStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SANCTUM_PIECE =
            PIECES.register("sanctum", () -> (StructurePieceType.ContextlessType) SanctumPiece::new);

    private ModStructures() {}
}
