package dev.santiagosantofimio.villagemender.audit;

import dev.santiagosantofimio.villagemender.Column;
import dev.santiagosantofimio.villagemender.DoorStairs;
import dev.santiagosantofimio.villagemender.Entrance;
import dev.santiagosantofimio.villagemender.StreetRamps;
import dev.santiagosantofimio.villagemender.Terrain;
import dev.santiagosantofimio.villagemender.VillageTheme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;

public final class RepairsCheck {
	private static final int LENGTH = 96;
	private static final int WIDTH = 3;
	private static final int SECTION = 16;
	private static final int TRIALS = 300;
	private static int failures;

	private static final class Ground implements BlockGetter {
		private final Map<BlockPos, BlockState> blocks = new HashMap<>();
		private final int[][] heights;
		private int section = -1;
		private int farthestRead;

		Ground(int[][] heights) {
			this.heights = heights;
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			if (section >= 0) {
				int beyond = Math.max(section * SECTION - pos.getX(), pos.getX() - (section * SECTION + SECTION - 1));
				farthestRead = Math.max(farthestRead, beyond);
			}
			BlockState placed = blocks.get(pos);
			if (placed != null) {
				return placed;
			}
			boolean inside = pos.getX() >= 0 && pos.getX() < LENGTH && pos.getZ() >= 0 && pos.getZ() < WIDTH;
			return inside && pos.getY() <= heights[pos.getX()][pos.getZ()] ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Override
		public BlockEntity getBlockEntity(BlockPos pos) {
			return null;
		}

		@Override
		public int getHeight() {
			return 384;
		}

		@Override
		public int getMinY() {
			return -64;
		}

		int top(int x, int z) {
			for (int y = 200; y > 0; y--) {
				if (!getBlockState(new BlockPos(x, y, z)).isAir()) {
					return y;
				}
			}
			return 0;
		}
	}

	public static void main(String[] args) {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		checkCliff(2);
		checkCliff(5);
		checkCliff(StreetRamps.MAX_RISE);
		checkTallCliffGetsALadder();
		checkStreetsStayLowBesideDoors();
		checkDipGetsABridge();
		checkFoundation();
		checkOrderDoesNotMatter();
		checkDoorStairs(2);
		checkDoorStairs(5);
		checkDoorStairs(DoorStairs.MAX_STEPS);
		checkNoStairsIntoARavine();
		if (failures > 0) {
			throw new IllegalStateException(failures + " repair checks failed");
		}
		System.out.println("All repair checks passed");
	}

	private static void checkCliff(int rise) {
		int[][] heights = cliff(rise);
		Ground ground = raiseInOrder(heights, sections());
		for (int x = 1; x < LENGTH; x++) {
			int step = Math.abs(ground.top(x, 1) - ground.top(x - 1, 1));
			if (step > 1) {
				fail("cliff of " + rise + " still has a step of " + step + " at x=" + x);
				return;
			}
		}
	}

	private static void checkTallCliffGetsALadder() {
		int rise = StreetRamps.MAX_RISE + 12;
		Ground ground = raiseInOrder(cliff(rise), sections());
		int foot = SECTION * 2 + 1;
		long ladders = ground.blocks.values().stream().filter(state -> state.is(Blocks.LADDER)).count();
		boolean climbable = true;
		for (int y = 71; y <= 70 + rise; y++) {
			boolean here = false;
			for (int z = 0; z < WIDTH; z++) {
				here |= ground.getBlockState(new BlockPos(foot, y, z)).is(Blocks.LADDER);
			}
			climbable &= here;
		}
		if (!climbable || ladders != rise) {
			fail("a tall cliff did not get exactly one ladder, ladder blocks: " + ladders);
		}
	}

	private static void checkStreetsStayLowBesideDoors() {
		Ground ground = new Ground(cliff(6));
		Set<Column> streets = new HashSet<>();
		Map<Column, Integer> limits = new HashMap<>();
		int foot = SECTION * 2 + 1;
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				streets.add(new Column(x, z));
				if (x >= foot - 1 && x <= foot) {
					limits.put(new Column(x, z), 70);
				}
			}
		}
		repair(ground, streets, List.of(), sections(), limits);
		if (ground.top(foot, 1) > 70 && !ground.getBlockState(new BlockPos(foot, ground.top(foot, 1), 1)).is(Blocks.LADDER)) {
			fail("a street beside a door was raised above it");
		}
	}

	private static void checkDipGetsABridge() {
		int[][] heights = new int[LENGTH][WIDTH];
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				heights[x][z] = x >= 30 && x < 36 ? 55 : 70;
			}
		}
		Ground ground = raiseInOrder(heights, sections());
		for (int x = 30; x < 36; x++) {
			for (int z = 0; z < WIDTH; z++) {
				if (ground.top(x, z) != 70 || !ground.getBlockState(new BlockPos(x, 69, z)).isAir()) {
					fail("the dip was not bridged at x=" + x + " z=" + z);
					return;
				}
			}
		}
	}

	private static void checkFoundation() {
		int[][] heights = new int[LENGTH][WIDTH];
		for (int[] row : heights) {
			java.util.Arrays.fill(row, 60);
		}
		Ground ground = new Ground(heights);
		Terrain terrain = new Terrain(ground, (pos, state) -> ground.blocks.put(pos.immutable(), state), ground::top);
		terrain.fillGapBelow(new Column(5, 1), 70, 24, Blocks.COBBLESTONE.defaultBlockState());
		terrain.fillGapBelow(new Column(6, 1), 100, 24, Blocks.COBBLESTONE.defaultBlockState());
		if (ground.blocks.size() != 9 || ground.top(5, 1) != 69) {
			fail("the foundation filled " + ground.blocks.size() + " blocks instead of 9");
		}
	}

	private static void checkOrderDoesNotMatter() {
		Random random = new Random(1);
		for (int trial = 0; trial < TRIALS; trial++) {
			int[][] heights = new int[LENGTH][WIDTH];
			int height = 70;
			for (int x = 0; x < LENGTH; x++) {
				if (random.nextInt(6) == 0) {
					height += random.nextInt(25) - 12;
				}
				for (int z = 0; z < WIDTH; z++) {
					heights[x][z] = height + (random.nextInt(10) == 0 ? random.nextInt(7) - 3 : 0);
				}
			}
			List<Entrance> entrances = new ArrayList<>();
			for (int x = 4; x < LENGTH - 12; x += 7 + random.nextInt(9)) {
				entrances.add(doorFacingEast(x, heights[x][1] + 1));
			}
			Set<Column> streets = new HashSet<>();
			for (int x = 0; x < LENGTH; x++) {
				for (int z = 0; z < WIDTH; z++) {
					if (random.nextInt(4) > 0) {
						streets.add(new Column(x, z));
					}
				}
			}
			Ground forward = new Ground(heights);
			repair(forward, streets, entrances, sections());
			List<Integer> shuffled = sections();
			Collections.shuffle(shuffled, random);
			Ground other = new Ground(heights);
			repair(other, streets, entrances, shuffled);
			if (!forward.blocks.equals(other.blocks)) {
				fail("trial " + trial + " depends on section order " + shuffled);
				return;
			}
		}
	}

	private static int[][] cliff(int rise) {
		int[][] heights = new int[LENGTH][WIDTH];
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				heights[x][z] = x < SECTION * 2 + 2 ? 70 : 70 + rise;
			}
		}
		return heights;
	}

	private static List<Integer> sections() {
		List<Integer> sections = new ArrayList<>();
		for (int section = 0; section < LENGTH / SECTION; section++) {
			sections.add(section);
		}
		return sections;
	}

	private static Ground raiseInOrder(int[][] heights, List<Integer> order) {
		Ground ground = new Ground(heights);
		Set<Column> streets = new HashSet<>();
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				streets.add(new Column(x, z));
			}
		}
		repair(ground, streets, List.of(), order);
		return ground;
	}

	private static void repair(Ground ground, Set<Column> streets, List<Entrance> entrances, List<Integer> order) {
		repair(ground, streets, entrances, order, Map.of());
	}

	private static void repair(Ground ground, Set<Column> streets, List<Entrance> entrances, List<Integer> order, Map<Column, Integer> limits) {
		Terrain terrain = new Terrain(ground, (pos, state) -> ground.blocks.put(pos.immutable(), state), ground::top);
		StreetRamps ramps = new StreetRamps(terrain, VillageTheme.PLAINS, streets, Map.of(), limits);
		DoorStairs stairs = new DoorStairs(terrain, VillageTheme.PLAINS, ramps, List.of());
		for (int section : order) {
			Predicate<Column> inSection = column -> column.x() / SECTION == section;
			ground.section = section;
			ramps.raise(inSection);
			ramps.addLadders(inSection);
			entrances.forEach(entrance -> stairs.build(entrance, inSection));
		}
		ground.section = -1;
		if (ground.farthestRead > SECTION) {
			fail("repairs read " + ground.farthestRead + " blocks outside the section");
		}
	}

	private static Entrance doorFacingEast(int x, int y) {
		return new Entrance(new BlockPos(x, y, 1), Direction.EAST, 0, new BoundingBox(x - 3, y, 0, x, y + 4, 2));
	}

	private static void checkDoorStairs(int drop) {
		int[][] heights = new int[LENGTH][WIDTH];
		int edge = SECTION * 2 - 3;
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				heights[x][z] = x <= edge ? 70 : 70 - drop;
			}
		}
		Ground ground = new Ground(heights);
		repair(ground, new HashSet<>(), List.of(doorFacingEast(edge, 71)), sections());
		for (int x = edge + 1; x <= edge + DoorStairs.MAX_STEPS; x++) {
			int step = Math.abs(ground.top(x, 1) - ground.top(x - 1, 1));
			if (step > 1) {
				fail("door drop of " + drop + " still has a step of " + step + " at x=" + x);
				return;
			}
		}
	}

	private static void checkNoStairsIntoARavine() {
		int[][] heights = new int[LENGTH][WIDTH];
		int edge = SECTION * 2 - 3;
		for (int x = 0; x < LENGTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				heights[x][z] = x <= edge ? 70 : 40;
			}
		}
		Ground ground = new Ground(heights);
		repair(ground, new HashSet<>(), List.of(doorFacingEast(edge, 71)), sections());
		if (!ground.blocks.isEmpty()) {
			fail("stairs were started over a ravine they cannot cross");
		}
	}

	private static void fail(String message) {
		failures++;
		System.out.println("FAILED " + message);
	}
}
