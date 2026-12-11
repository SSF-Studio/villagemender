package dev.santiagosantofimio.villagemender;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class VillageRepair {
	private static final int PRUNE_DISTANCE = 5;
	private static final int PRUNE_HALF_WIDTH = 2;
	private static final int PRUNE_HEIGHT = 3;
	private static final int MAX_FOUNDATION = 24;

	private VillageRepair() {
	}

	static boolean run(WorldGenLevel level) {
		if (!(level instanceof WorldGenRegion region)) {
			return false;
		}
		ChunkPos chunk = region.getCenter();
		boolean repaired = false;
		for (VillageTheme theme : VillageTheme.ALL) {
			for (StructureStart village : villagesAround(region, chunk, theme)) {
				repair(region, chunk, village, theme);
				repaired = true;
			}
		}
		return repaired;
	}

	private static Set<StructureStart> villagesAround(WorldGenRegion region, ChunkPos chunk, VillageTheme theme) {
		Set<StructureStart> villages = new LinkedHashSet<>();
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				villages.addAll(Game.startsAt(region, Game.chunkX(chunk) + x, Game.chunkZ(chunk) + z, theme.structure()));
			}
		}
		return villages;
	}

	private static void repair(WorldGenRegion region, ChunkPos chunk, StructureStart village, VillageTheme theme) {
		VillageLayout layout = VillageLayout.of(village, Game.templates(region.getLevel()), theme);
		Terrain terrain = new Terrain(
			region,
			(pos, state) -> region.setBlock(pos, state, Block.UPDATE_CLIENTS),
			(x, z) -> region.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)
		);
		StreetRamps ramps = new StreetRamps(terrain, theme, layout.streets(), layout.anchors(), layout.streetLimits());
		DoorStairs stairs = new DoorStairs(terrain, theme, ramps, layout.buildings());
		Predicate<Column> inChunk = column -> column.x() >> 4 == Game.chunkX(chunk) && column.z() >> 4 == Game.chunkZ(chunk);
		layout.floors().forEach((column, floor) -> {
			if (inChunk.test(column)) {
				terrain.fillGapBelow(column, floor, MAX_FOUNDATION, theme.foundation().defaultBlockState());
			}
		});
		ramps.raise(inChunk);
		ramps.addLadders(inChunk);
		layout.entrances().forEach(entrance -> {
			stairs.build(entrance, inChunk);
			prune(terrain, chunk, entrance);
		});
	}

	private static void prune(Terrain terrain, ChunkPos chunk, Entrance entrance) {
		Direction side = entrance.outward().getClockWise();
		for (int distance = 1; distance <= PRUNE_DISTANCE; distance++) {
			for (int across = -PRUNE_HALF_WIDTH; across <= PRUNE_HALF_WIDTH; across++) {
				BlockPos foot = entrance.door().relative(entrance.outward(), distance).relative(side, across);
				if (Math.abs((foot.getX() >> 4) - Game.chunkX(chunk)) > 1 || Math.abs((foot.getZ() >> 4) - Game.chunkZ(chunk)) > 1) {
					continue;
				}
				for (int height = 0; height < PRUNE_HEIGHT; height++) {
					terrain.pruneNaturalLeaves(foot.above(height));
				}
			}
		}
	}
}
