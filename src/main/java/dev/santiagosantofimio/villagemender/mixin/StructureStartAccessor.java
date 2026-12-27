package dev.santiagosantofimio.villagemender.mixin;

import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StructureStart.class)
public interface StructureStartAccessor {
	@Mutable
	@Accessor("pieceContainer")
	void villagemender$keepPieces(PiecesContainer pieces);
}
