package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class VillageTrees {
	private static final int CLEARANCE = 3;

	private VillageTrees() {
	}

	public static boolean crowdsHouse(LevelAccessor level, BlockPos trunk) {
		if (!Settings.get().keepTreesOffHouses() || !(level instanceof WorldGenRegion region)) {
			return false;
		}
		StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
		for (StructureStart start : Villages.around(structures, new ChunkPos(trunk.getX() >> 4, trunk.getZ() >> 4))) {
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof PoolElementStructurePiece pooled
					&& VillagePieces.isHouse(pooled, start.getPieces().getFirst())
					&& crowds(pooled.getBoundingBox(), trunk.getX(), trunk.getZ())) {
					return true;
				}
			}
		}
		return false;
	}

	static boolean crowds(BoundingBox house, int x, int z) {
		return x >= house.minX() - CLEARANCE && x <= house.maxX() + CLEARANCE
			&& z >= house.minZ() - CLEARANCE && z <= house.maxZ() + CLEARANCE;
	}
}
