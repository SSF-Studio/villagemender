package dev.santiagosantofimio.villagemender;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;

public final class VillageGround {
	private static final float FLAT_MARGIN = 2.0F;
	private static final float FIRMNESS = 2.0F;
	private static final float REACH = 11.0F;
	private static final float ROUGHNESS = 1.6F;
	private static final int ROUGHNESS_SCALE = 5;
	private static final float BANK_STEEPENING = 6.0F;
	private static final int MAX_FILL_DEPTH = 24;
	private static final int CUT_HEIGHT = 24;
	private static final int UNCARVED_DEPTH = 12;
	private static final float UNCARVED_REACH = 8.0F;
	private static final int WATER_LEVEL = 63;
	private static final int CHUNK = 16;

	private record Area(BoundingBox box, boolean house, int ground) {
	}

	private record Point(int x, int z, int ground) {
	}

	private record Surface(float height, float distance, boolean dry) {
		static final Surface UNTOUCHED = new Surface(0, REACH, false);
	}

	private final List<Area> areas;
	private final List<Point> points;
	private final BoundingBox bounds;
	private volatile Surface[] surfaces;

	private VillageGround(List<Area> areas, List<Point> points, BoundingBox bounds) {
		this.areas = areas;
		this.points = points;
		this.bounds = bounds;
	}

	public static VillageGround forShaping(StructureManager structures, ChunkPos chunk) {
		return Settings.get().shapeGround() ? around(structures, chunk) : null;
	}

	public static VillageGround forCarving(StructureManager structures, ChunkPos chunk) {
		return Settings.get().blockCavesUnderVillages() ? around(structures, chunk) : null;
	}

	private static VillageGround around(StructureManager structures, ChunkPos chunk) {
		List<Area> areas = new ArrayList<>();
		List<Point> points = new ArrayList<>();
		for (StructureStart start : Villages.around(structures, chunk)) {
			for (StructurePiece piece : start.getPieces()) {
				if (VillagePieces.isBuilt(piece) && piece instanceof PoolElementStructurePiece pooled) {
					boolean house = VillagePieces.isHouse(pooled, start.getPieces().getFirst());
					areas.add(new Area(pooled.getBoundingBox(), house, pooled.getBoundingBox().minY() + pooled.getGroundLevelDelta()));
					if (!VillagePieces.isRigid(pooled)) {
						for (JigsawJunction junction : pooled.getJunctions()) {
							points.add(new Point(junction.getSourceX(), junction.getSourceZ(), junction.getSourceGroundY()));
						}
					}
				}
			}
		}
		if (points.isEmpty() && areas.stream().noneMatch(Area::house)) {
			return null;
		}
		return new VillageGround(areas, points, bounds(areas, points, chunk));
	}

	public BoundingBox bounds() {
		return bounds;
	}

	public boolean holdsUp(int x, int y, int z) {
		Surface surface = cachedSurface(x, z);
		return surface.distance() < UNCARVED_REACH && y >= surface.height() - UNCARVED_DEPTH;
	}

	public float density(int x, int y, int z) {
		Surface surface = cachedSurface(x, z);
		if (surface.distance() >= REACH) {
			return 0;
		}
		if (surface.distance() <= FLAT_MARGIN) {
			return firmGround(surface, y);
		}
		float margin = surface.distance() - FLAT_MARGIN;
		float bank = margin + margin * margin / BANK_STEEPENING;
		float center = y + 0.5F;
		float fillTop = surface.height() - bank;
		if (center < fillTop) {
			boolean tooDeep = surface.height() - center > MAX_FILL_DEPTH;
			return isWater(surface, y) || tooDeep ? 0 : Math.min(1.0F, fillTop - center);
		}
		return -Math.clamp(center - surface.height() - bank, 0.0F, 1.0F);
	}

	private static float firmGround(Surface surface, int y) {
		float depth = surface.height() - y - 0.5F;
		if (depth <= 0) {
			return -FIRMNESS;
		}
		return isWater(surface, y) || depth > MAX_FILL_DEPTH ? 0 : FIRMNESS;
	}

	private static boolean isWater(Surface surface, int y) {
		return y < WATER_LEVEL && !surface.dry();
	}

	private Surface cachedSurface(int x, int z) {
		Surface[] known = surfaces;
		if (known == null) {
			known = chunkSurfaces();
			surfaces = known;
		}
		int column = Math.clamp(z - bounds.minZ(), 0, CHUNK - 1) * CHUNK + Math.clamp(x - bounds.minX(), 0, CHUNK - 1);
		return known[column];
	}

	private Surface[] chunkSurfaces() {
		Surface[] result = new Surface[CHUNK * CHUNK];
		GentleSlopes slopes = null;
		for (int dz = 0; dz < CHUNK; dz++) {
			for (int dx = 0; dx < CHUNK; dx++) {
				int x = bounds.minX() + dx;
				int z = bounds.minZ() + dz;
				float nearest = nearest(x, z);
				if (nearest >= REACH + ROUGHNESS) {
					result[dz * CHUNK + dx] = Surface.UNTOUCHED;
					continue;
				}
				if (slopes == null) {
					slopes = GentleSlopes.around(bounds.minX(), bounds.minZ(), CHUNK, this::houseGround, this::blendedGround);
				}
				float height = slopes.height(x, z);
				float ragged = nearest <= FLAT_MARGIN ? nearest : Math.max(FLAT_MARGIN, nearest + roughness(x, z));
				result[dz * CHUNK + dx] = new Surface(height, ragged, slopes.reachesBelow(WATER_LEVEL - 0.5F, x, z));
			}
		}
		return result;
	}

	private float nearest(int x, int z) {
		float nearest = REACH + ROUGHNESS;
		for (Area area : areas) {
			nearest = Math.min(nearest, distance(area.box(), x, z));
		}
		return nearest;
	}

	private float houseGround(int x, int z) {
		for (Area area : areas) {
			if (area.house() && distance(area.box(), x, z) == 0) {
				return area.ground();
			}
		}
		return Float.NaN;
	}

	private float blendedGround(int x, int z) {
		double total = 0;
		double weights = 0;
		for (Point point : points) {
			double dx = x - point.x();
			double dz = z - point.z();
			double squared = dx * dx + dz * dz;
			double weight = 1.0 / (squared * Math.sqrt(squared) + 0.5);
			total += weight * point.ground();
			weights += weight;
		}
		for (Area area : areas) {
			if (area.house()) {
				double distance = distance(area.box(), x, z);
				double weight = 4.0 / (distance * distance * distance + 0.5);
				total += weight * area.ground();
				weights += weight;
			}
		}
		return (float) (total / weights);
	}

	private static float roughness(int x, int z) {
		int cellX = Math.floorDiv(x, ROUGHNESS_SCALE);
		int cellZ = Math.floorDiv(z, ROUGHNESS_SCALE);
		float alongX = (x - cellX * ROUGHNESS_SCALE) / (float) ROUGHNESS_SCALE;
		float alongZ = (z - cellZ * ROUGHNESS_SCALE) / (float) ROUGHNESS_SCALE;
		float near = Mth.lerp(alongX, corner(cellX, cellZ), corner(cellX + 1, cellZ));
		float far = Mth.lerp(alongX, corner(cellX, cellZ + 1), corner(cellX + 1, cellZ + 1));
		return Mth.lerp(alongZ, near, far) * ROUGHNESS;
	}

	private static float corner(int x, int z) {
		return (Mth.getSeed(x, 0, z) >>> 16 & 1023) / 511.5F - 1.0F;
	}

	private static float distance(BoundingBox box, int x, int z) {
		int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
		int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
		return (float) Math.sqrt((double) dx * dx + dz * dz);
	}

	private static BoundingBox bounds(List<Area> areas, List<Point> points, ChunkPos chunk) {
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (Area area : areas) {
			if (area.house()) {
				lowest = Math.min(lowest, area.ground());
				highest = Math.max(highest, area.ground());
			}
		}
		for (Point point : points) {
			lowest = Math.min(lowest, point.ground());
			highest = Math.max(highest, point.ground());
		}
		return new BoundingBox(
			chunk.getMinBlockX(), lowest - MAX_FILL_DEPTH, chunk.getMinBlockZ(),
			chunk.getMaxBlockX(), highest + CUT_HEIGHT, chunk.getMaxBlockZ()
		);
	}
}
