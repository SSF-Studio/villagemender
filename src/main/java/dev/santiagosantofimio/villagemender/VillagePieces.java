package dev.santiagosantofimio.villagemender;

import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

final class VillagePieces {
	private static final int SMALLEST_HOUSE_AREA = 15;

	private VillagePieces() {
	}

	static boolean isBuilt(StructurePiece piece) {
		return piece instanceof PoolElementStructurePiece pooled && !(pooled.getElement() instanceof FeaturePoolElement);
	}

	static boolean isRigid(PoolElementStructurePiece piece) {
		return piece.getElement().getProjection() == StructureTemplatePool.Projection.RIGID;
	}

	static boolean isHouse(PoolElementStructurePiece piece, Object center) {
		return isBuilt(piece)
			&& isRigid(piece)
			&& piece.getBoundingBox().getXSpan() * piece.getBoundingBox().getZSpan() >= SMALLEST_HOUSE_AREA
			&& (piece == center || standsByStreet(piece));
	}

	private static boolean standsByStreet(PoolElementStructurePiece piece) {
		return piece.getJunctions().stream()
			.anyMatch(junction -> junction.getDestProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING);
	}
}
