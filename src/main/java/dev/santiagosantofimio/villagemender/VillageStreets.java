package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

public final class VillageStreets {
	private static final int SURROUNDED = 2;
	private static final int HEADROOM = 3;
	private static final int SURFACE_MARGIN = 2;

	private VillageStreets() {
	}

	public static boolean isOnStreet(LevelReader level, BlockPos pos) {
		return Settings.get().keepTreesOffHouses() && (isPath(level, pos.below()) || standsOnStreet(level, pos));
	}

	public static boolean hangsOverStreet(LevelSimulatedReader level, BlockPos leaf) {
		if (!Settings.get().keepTreesOffHouses() || !(level instanceof WorldGenRegion region)) {
			return false;
		}
		for (int height = 1; height <= HEADROOM; height++) {
			BlockPos ground = leaf.below(height);
			if (isPath(region, ground) || region.getBlockState(ground).is(Blocks.GRASS_BLOCK) && standsOnStreet(region, ground.above())) {
				return !Villages.near(region).isEmpty();
			}
		}
		return false;
	}

	public static void clearHeadroom(WorldGenLevel level, PoolElementStructurePiece street, BoundingBox area) {
		if (!Settings.get().keepTreesOffHouses() || VillagePieces.isRigid(street)) {
			return;
		}
		BoundingBox box = street.getBoundingBox();
		for (int x = Math.max(box.minX(), area.minX()); x <= Math.min(box.maxX(), area.maxX()); x++) {
			for (int z = Math.max(box.minZ(), area.minZ()); z <= Math.min(box.maxZ(), area.maxZ()); z++) {
				int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
				for (int y = surface + SURFACE_MARGIN; y >= surface - SURFACE_MARGIN; y--) {
					if (isPath(level, new BlockPos(x, y, z))) {
						clearColumn(level, new BlockPos(x, y, z));
						break;
					}
				}
			}
		}
	}

	static boolean standsOnStreet(LevelReader level, BlockPos pos) {
		int paths = 0;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos ground = pos.relative(side).below();
			if (isPath(level, ground) || isPath(level, ground.above()) || isPath(level, ground.below())) {
				paths++;
			}
		}
		return paths >= SURROUNDED;
	}

	private static void clearColumn(WorldGenLevel level, BlockPos path) {
		for (int height = 1; height <= HEADROOM; height++) {
			BlockPos pos = path.above(height);
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof LeavesBlock || state.getBlock() instanceof CactusBlock) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	private static boolean isPath(LevelReader level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.DIRT_PATH) || state.is(Blocks.SMOOTH_SANDSTONE);
	}
}
