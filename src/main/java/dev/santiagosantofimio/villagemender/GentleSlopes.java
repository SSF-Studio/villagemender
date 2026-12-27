package dev.santiagosantofimio.villagemender;

import java.util.Arrays;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

final class GentleSlopes {
	private static final float MAX_SLOPE = 0.75F;
	private static final int FREE_STEP = 2;
	private static final float DOORSTEP_SINKING = 0.25F;
	private static final int LOWLAND_REACH = 8;

	interface Ground {
		float at(int x, int z);
	}

	private final int minX;
	private final int minZ;
	private final int width;
	private final float[] heights;
	private final float lowest;

	private GentleSlopes(int minX, int minZ, int width, float[] heights) {
		this.minX = minX;
		this.minZ = minZ;
		this.width = width;
		this.heights = heights;
		float least = Float.POSITIVE_INFINITY;
		for (float height : heights) {
			least = Math.min(least, height);
		}
		this.lowest = least;
	}

	static GentleSlopes over(BoundingBox box, Ground fixed, Ground blended) {
		int width = box.getXSpan();
		int columns = width * box.getZSpan();
		float[] ceiling = filled(columns, Float.POSITIVE_INFINITY);
		float[] floor = filled(columns, Float.NEGATIVE_INFINITY);
		float[] fixedCeiling = ceiling.clone();
		float[] fixedFloor = floor.clone();
		float[] houses = new float[columns];
		for (int i = 0; i < columns; i++) {
			int x = box.minX() + i % width;
			int z = box.minZ() + i / width;
			houses[i] = fixed.at(x, z);
			if (!Float.isNaN(houses[i])) {
				fixedCeiling[i] = houses[i];
				fixedFloor[i] = houses[i];
				continue;
			}
			float ground = blended.at(x, z);
			if (!Float.isNaN(ground)) {
				ceiling[i] = ground;
				floor[i] = ground;
			}
		}
		keepDoorsteps(fixedCeiling, fixedFloor, houses, width);
		lowerToSlope(ceiling, width, MAX_SLOPE);
		raiseToSlope(floor, width, MAX_SLOPE);
		lowerToSlope(fixedCeiling, width, MAX_SLOPE);
		raiseToSlope(fixedFloor, width, MAX_SLOPE);
		float[] heights = new float[columns];
		for (int i = 0; i < heights.length; i++) {
			if (!Float.isNaN(houses[i])) {
				heights[i] = houses[i];
			} else if (fixedFloor[i] > fixedCeiling[i]) {
				heights[i] = (fixedFloor[i] + fixedCeiling[i]) / 2;
			} else {
				heights[i] = Math.clamp((ceiling[i] + floor[i]) / 2, fixedFloor[i], fixedCeiling[i]);
			}
		}
		return new GentleSlopes(box.minX(), box.minZ(), width, heights);
	}

	static float[] soften(float[] heights, int size, float slope) {
		float[] ceiling = heights.clone();
		float[] floor = heights.clone();
		lowerToSlope(ceiling, size, slope);
		raiseToSlope(floor, size, slope);
		float[] softened = new float[heights.length];
		for (int i = 0; i < softened.length; i++) {
			softened[i] = (ceiling[i] + floor[i]) / 2;
		}
		return softened;
	}

	static boolean canJoin(int rise, int distance) {
		return rise <= FREE_STEP + distance * MAX_SLOPE;
	}

	float height(int x, int z) {
		return heights[(z - minZ) * width + x - minX];
	}

	int lowestFreeHeight(BoundingBox box) {
		float least = Float.POSITIVE_INFINITY;
		for (int z = box.minZ(); z <= box.maxZ(); z++) {
			for (int x = box.minX(); x <= box.maxX(); x++) {
				least = Math.min(least, height(x, z));
			}
		}
		return (int) Math.ceil(least - 0.5F);
	}

	boolean reachesBelow(float level, int x, int z) {
		if (lowest >= level) {
			return false;
		}
		for (int dz = -LOWLAND_REACH; dz <= LOWLAND_REACH; dz++) {
			for (int dx = -LOWLAND_REACH; dx <= LOWLAND_REACH; dx++) {
				if (height(x + dx, z + dz) < level) {
					return true;
				}
			}
		}
		return false;
	}

	private static void keepDoorsteps(float[] ceiling, float[] floor, float[] houses, int width) {
		for (int i = 0; i < houses.length; i++) {
			if (Float.isNaN(houses[i])) {
				continue;
			}
			if (i % width > 0) {
				limitDoorstep(ceiling, floor, houses, i - 1, houses[i]);
			}
			if (i % width < width - 1) {
				limitDoorstep(ceiling, floor, houses, i + 1, houses[i]);
			}
			if (i >= width) {
				limitDoorstep(ceiling, floor, houses, i - width, houses[i]);
			}
			if (i + width < houses.length) {
				limitDoorstep(ceiling, floor, houses, i + width, houses[i]);
			}
		}
	}

	private static void limitDoorstep(float[] ceiling, float[] floor, float[] houses, int column, float house) {
		if (Float.isNaN(houses[column])) {
			ceiling[column] = Math.min(ceiling[column], house);
			floor[column] = Math.max(floor[column], house - DOORSTEP_SINKING);
		}
	}

	private static void raiseToSlope(float[] heights, int width, float slope) {
		negate(heights);
		lowerToSlope(heights, width, slope);
		negate(heights);
	}

	private static void lowerToSlope(float[] heights, int width, float slope) {
		for (int i = 0; i < heights.length; i++) {
			if (i % width > 0) {
				heights[i] = Math.min(heights[i], heights[i - 1] + slope);
			}
			if (i >= width) {
				heights[i] = Math.min(heights[i], heights[i - width] + slope);
			}
		}
		for (int i = heights.length - 1; i >= 0; i--) {
			if (i % width < width - 1) {
				heights[i] = Math.min(heights[i], heights[i + 1] + slope);
			}
			if (i + width < heights.length) {
				heights[i] = Math.min(heights[i], heights[i + width] + slope);
			}
		}
	}

	private static void negate(float[] heights) {
		for (int i = 0; i < heights.length; i++) {
			heights[i] = -heights[i];
		}
	}

	private static float[] filled(int columns, float value) {
		float[] result = new float[columns];
		Arrays.fill(result, value);
		return result;
	}
}
