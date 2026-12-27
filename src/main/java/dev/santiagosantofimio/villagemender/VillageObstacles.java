package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class VillageObstacles {
	public static final int FALLEN_TREE_REACH = 11;
	public static final int ICEBERG_REACH = 11;
	public static final int MUSHROOM_REACH = 3;
	public static final int ROOTS_REACH = 8;
	public static final int SPRING_REACH = 10;
	public static final int WELL_REACH = 3;
	private static final int BOULDER_REACH = 3;
	private static final int ICE_SPIKE_REACH = 4;

	private VillageObstacles() {
	}

	public static boolean boulderBlocksVillage(LevelReader level, BlockPos boulder) {
		return blocksVillage(level, boulder, BOULDER_REACH);
	}

	public static boolean iceSpikeBlocksVillage(LevelReader level, BlockPos spike) {
		return blocksVillage(level, spike, ICE_SPIKE_REACH);
	}

	public static boolean blocksVillage(LevelReader level, BlockPos pos, int reach) {
		if (!Settings.get().keepTreesOffHouses()) {
			return false;
		}
		for (StructureStart start : Villages.near(level)) {
			for (StructurePiece piece : start.getPieces()) {
				if (VillagePieces.isBuilt(piece) && touches(piece.getBoundingBox(), pos, reach)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean touches(BoundingBox piece, BlockPos pos, int reach) {
		return piece.intersects(pos.getX() - reach, pos.getZ() - reach, pos.getX() + reach, pos.getZ() + reach);
	}
}
