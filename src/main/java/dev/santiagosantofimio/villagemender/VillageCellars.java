package dev.santiagosantofimio.villagemender;

import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

public final class VillageCellars {
	private static final int SHALLOWEST_CELLAR = 3;
	private static final ThreadLocal<Boolean> DIGGING = ThreadLocal.withInitial(() -> false);

	private VillageCellars() {
	}

	public static void beginPlacing(PoolElementStructurePiece piece) {
		DIGGING.set(Settings.get().shapeGround()
			&& VillagePieces.isRigid(piece)
			&& piece.getGroundLevelDelta() >= SHALLOWEST_CELLAR
			&& VillagePieces.streetJunction(piece).isPresent());
	}

	public static void endPlacing() {
		DIGGING.remove();
	}

	public static StructurePlaceSettings digOut(StructurePlaceSettings settings) {
		return DIGGING.get()
			? settings.popProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
			: settings;
	}
}
