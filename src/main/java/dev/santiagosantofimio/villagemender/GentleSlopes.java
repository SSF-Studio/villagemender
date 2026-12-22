package dev.santiagosantofimio.villagemender;

import java.util.Arrays;

final class GentleSlopes {
	private static final int OVERLAP = 14;
	private static final float MAX_SLOPE = 0.75F;
	private static final int LOWLAND_REACH = 8;

	interface Ground {
		float at(int x, int z);
	}

	private final int minX;
	private final int minZ;
	private final int size;
	private final float[] heights;
	private final float lowest;

	private GentleSlopes(int minX, int minZ, int size, float[] heights) {
		this.minX = minX;
		this.minZ = minZ;
		this.size = size;
		this.heights = heights;
		float least = Float.POSITIVE_INFINITY;
		for (float height : heights) {
			least = Math.min(least, height);
		}
		this.lowest = least;
	}

	static GentleSlopes around(int chunkX, int chunkZ, int chunkSize, Ground fixed, Ground blended) {
		int size = chunkSize + 2 * OVERLAP;
		int minX = chunkX - OVERLAP;
		int minZ = chunkZ - OVERLAP;
		float[] ceiling = filled(size, Float.POSITIVE_INFINITY);
		float[] floor = filled(size, Float.NEGATIVE_INFINITY);
		float[] fixedCeiling = ceiling.clone();
		float[] fixedFloor = floor.clone();
		for (int i = 0; i < size * size; i++) {
			int x = minX + i % size;
			int z = minZ + i / size;
			float house = fixed.at(x, z);
			if (Float.isNaN(house)) {
				ceiling[i] = blended.at(x, z);
				floor[i] = ceiling[i];
			} else {
				fixedCeiling[i] = house;
				fixedFloor[i] = house;
			}
		}
		lowerToSlope(ceiling, size);
		raiseToSlope(floor, size);
		lowerToSlope(fixedCeiling, size);
		raiseToSlope(fixedFloor, size);
		float[] heights = new float[size * size];
		for (int i = 0; i < heights.length; i++) {
			heights[i] = fixedFloor[i] > fixedCeiling[i]
				? (fixedFloor[i] + fixedCeiling[i]) / 2
				: Math.clamp((ceiling[i] + floor[i]) / 2, fixedFloor[i], fixedCeiling[i]);
		}
		return new GentleSlopes(minX, minZ, size, heights);
	}

	float height(int x, int z) {
		return heights[(z - minZ) * size + x - minX];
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

	private static void raiseToSlope(float[] heights, int size) {
		negate(heights);
		lowerToSlope(heights, size);
		negate(heights);
	}

	private static void lowerToSlope(float[] heights, int size) {
		for (int i = 0; i < heights.length; i++) {
			if (i % size > 0) {
				heights[i] = Math.min(heights[i], heights[i - 1] + MAX_SLOPE);
			}
			if (i >= size) {
				heights[i] = Math.min(heights[i], heights[i - size] + MAX_SLOPE);
			}
		}
		for (int i = heights.length - 1; i >= 0; i--) {
			if (i % size < size - 1) {
				heights[i] = Math.min(heights[i], heights[i + 1] + MAX_SLOPE);
			}
			if (i + size < heights.length) {
				heights[i] = Math.min(heights[i], heights[i + size] + MAX_SLOPE);
			}
		}
	}

	private static void negate(float[] heights) {
		for (int i = 0; i < heights.length; i++) {
			heights[i] = -heights[i];
		}
	}

	private static float[] filled(int size, float value) {
		float[] result = new float[size * size];
		Arrays.fill(result, value);
		return result;
	}
}
