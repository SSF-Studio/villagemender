package dev.santiagosantofimio.villagemender;

import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

final class VillagePieces {
	private static final int SMALLEST_HOUSE_AREA = 25;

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
			&& isHouseSized(piece.getBoundingBox())
			&& (piece == center || streetJunction(piece).isPresent());
	}

	static boolean isDecoration(PoolElementStructurePiece piece, Object center) {
		return isRigid(piece) && !isHouse(piece, center) && streetJunction(piece).isPresent();
	}

	static boolean isHouseSized(BoundingBox box) {
		return box.getXSpan() * box.getZSpan() >= SMALLEST_HOUSE_AREA;
	}

	static Optional<JigsawJunction> streetJunction(PoolElementStructurePiece piece) {
		return piece.getJunctions().stream()
			.filter(junction -> junction.getDestProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING)
			.findFirst();
	}
}
