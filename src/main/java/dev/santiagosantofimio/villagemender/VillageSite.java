package dev.santiagosantofimio.villagemender;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

public final class VillageSite {
	private static final int GRID = 8;
	private static final int BLUR_REACH = 1;
	private static final int FREE_RISE = 3;
	private static final int BLOCKS_PER_EXTRA_RISE = 8;
	private static final int SAMPLE_SPACING = 4;

	private final ChunkGenerator generator;
	private final LevelHeightAccessor heights;
	private final RandomState randomState;
	private final int centerX;
	private final int centerZ;
	private final int centerGround;
	private final Map<Long, Integer> terrain = new HashMap<>();
	private final Map<Long, Float> nodes = new HashMap<>();

	private VillageSite(ChunkGenerator generator, LevelHeightAccessor heights, RandomState randomState, PoolElementStructurePiece center) {
		this.generator = generator;
		this.heights = heights;
		this.randomState = randomState;
		this.centerX = center.getBoundingBox().getCenter().getX();
		this.centerZ = center.getBoundingBox().getCenter().getZ();
		this.centerGround = center.getBoundingBox().minY() + center.getGroundLevelDelta();
	}

	public static VillageSite of(ChunkGenerator generator, LevelHeightAccessor heights, RandomState randomState, List<?> pieces) {
		return Settings.get().gentleLayout() && Villages.isGenerating()
			? new VillageSite(generator, heights, randomState, (PoolElementStructurePiece) pieces.getFirst())
			: null;
	}

	public int ground(int x, int z) {
		int gridX = Math.floorDiv(x, GRID);
		int gridZ = Math.floorDiv(z, GRID);
		float alongX = (x - gridX * GRID) / (float) GRID;
		float alongZ = (z - gridZ * GRID) / (float) GRID;
		float near = node(gridX, gridZ) + (node(gridX + 1, gridZ) - node(gridX, gridZ)) * alongX;
		float far = node(gridX, gridZ + 1) + (node(gridX + 1, gridZ + 1) - node(gridX, gridZ + 1)) * alongX;
		return Math.round(near + (far - near) * alongZ);
	}

	public boolean accepts(List<?> pieces, PoolElementStructurePiece source, StructurePoolElement element, BoundingBox box) {
		if (source.getBoundingBox().isInside(box.getCenter().getX(), source.getBoundingBox().minY(), box.getCenter().getZ())) {
			return true;
		}
		if (element instanceof FeaturePoolElement) {
			return isClearOfHouses(pieces, box);
		}
		for (int x : samples(box.minX(), box.maxX())) {
			for (int z : samples(box.minZ(), box.maxZ())) {
				if (Math.abs(terrain(x, z) - ground(x, z)) > Settings.get().maxEarthwork()) {
					return false;
				}
			}
		}
		return true;
	}

	private float node(int gridX, int gridZ) {
		Float known = nodes.get(key(gridX, gridZ));
		if (known != null) {
			return known;
		}
		int total = 0;
		int count = 0;
		for (int dx = -BLUR_REACH; dx <= BLUR_REACH; dx++) {
			for (int dz = -BLUR_REACH; dz <= BLUR_REACH; dz++) {
				int x = (gridX + dx) * GRID;
				int z = (gridZ + dz) * GRID;
				int allowed = FREE_RISE + (int) Math.hypot(x - centerX, z - centerZ) / BLOCKS_PER_EXTRA_RISE;
				total += Math.clamp(terrain(x, z), centerGround - allowed, centerGround + allowed);
				count++;
			}
		}
		float value = total / (float) count;
		nodes.put(key(gridX, gridZ), value);
		return value;
	}

	private int terrain(int x, int z) {
		return terrain.computeIfAbsent(key(x, z),
			position -> generator.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, randomState));
	}

	private static boolean isClearOfHouses(List<?> pieces, BoundingBox tree) {
		if (!Settings.get().keepTreesOffHouses()) {
			return true;
		}
		return pieces.stream()
			.map(PoolElementStructurePiece.class::cast)
			.filter(piece -> VillagePieces.isHouse(piece, pieces.getFirst()))
			.noneMatch(piece -> VillageTrees.crowds(piece.getBoundingBox(), tree.getCenter().getX(), tree.getCenter().getZ()));
	}

	private static int[] samples(int from, int to) {
		int count = Math.max(1, (to - from + SAMPLE_SPACING - 1) / SAMPLE_SPACING);
		int[] positions = new int[count + 1];
		for (int i = 0; i <= count; i++) {
			positions[i] = from + (to - from) * i / count;
		}
		return positions;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}
}
