package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class VillageLakes {
	private static final int LAKE_REACH = 8;
	private static final int LAKE_HEIGHT = 4;
	private static final int SOLID_DEPTH = 12;

	private VillageLakes() {
	}

	public static boolean floodsVillage(LevelReader level, BlockPos lake) {
		if (!Settings.get().blockCavesUnderVillages()) {
			return false;
		}
		for (StructureStart start : Villages.near(level)) {
			for (StructurePiece piece : start.getPieces()) {
				if (VillagePieces.isBuilt(piece) && reaches(lake, piece.getBoundingBox())) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean reaches(BlockPos lake, BoundingBox piece) {
		return lake.getY() + LAKE_HEIGHT >= piece.minY() - SOLID_DEPTH
			&& piece.intersects(lake.getX() - LAKE_REACH, lake.getZ() - LAKE_REACH, lake.getX() + LAKE_REACH, lake.getZ() + LAKE_REACH);
	}
}
