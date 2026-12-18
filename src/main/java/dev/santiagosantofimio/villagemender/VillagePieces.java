package dev.santiagosantofimio.villagemender;

import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

final class VillagePieces {
	private VillagePieces() {
	}

	static boolean isVillage(StructurePiece piece) {
		return piece instanceof PoolElementStructurePiece pooled
			&& pooled.getElement() instanceof SinglePoolElement element
			&& Game.templatePath(element).startsWith("village/");
	}

	static boolean isRigid(StructurePoolElement element) {
		return element.getProjection() == StructureTemplatePool.Projection.RIGID;
	}

	static boolean isHouse(StructurePoolElement element) {
		if (!(element instanceof SinglePoolElement single)) {
			return false;
		}
		String name = Game.templatePath(single);
		return name.contains("/houses/") || name.contains("/town_centers/");
	}
}
