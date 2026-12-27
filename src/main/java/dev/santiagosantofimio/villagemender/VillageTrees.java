package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class VillageTrees {
	private static final int CLEARANCE = 3;

	private VillageTrees() {
	}

	public static boolean crowdsHouse(LevelReader level, BlockPos trunk) {
		if (!Settings.get().keepTreesOffHouses()) {
			return false;
		}
		for (StructureStart start : Villages.near(level)) {
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof PoolElementStructurePiece pooled
					&& VillagePieces.isHouse(pooled, start.getPieces().getFirst())
					&& crowds(pooled.getBoundingBox(), trunk.getX(), trunk.getZ())) {
					return true;
				}
			}
			if (VillageStreets.standsOnStreet(level, trunk)) {
				return true;
			}
		}
		return false;
	}

	static boolean crowds(BoundingBox house, int x, int z) {
		return x >= house.minX() - CLEARANCE && x <= house.maxX() + CLEARANCE
			&& z >= house.minZ() - CLEARANCE && z <= house.maxZ() + CLEARANCE;
	}
}
