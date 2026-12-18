package dev.santiagosantofimio.villagemender;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

public final class VillageGround {
	private static final float FLAT_MARGIN = 2.0F;
	private static final float REACH = 11.0F;
	private static final float ROUGHNESS = 1.6F;
	private static final int ROUGHNESS_SCALE = 5;
	private static final float BANK_STEEPENING = 6.0F;
	private static final int MAX_FILL_DEPTH = 24;
	private static final int CUT_HEIGHT = 24;
	private static final int UNCARVED_DEPTH = 12;
	private static final float UNCARVED_REACH = 8.0F;
	private static final int WATER_LEVEL = 63;

	private record Area(BoundingBox box, boolean house, int ground) {
	}

	private record Point(int x, int z, int ground) {
	}

	private record Surface(float height, float distance) {
		static final Surface UNTOUCHED = new Surface(0, REACH);
	}

	private final List<Area> areas;
	private final List<Point> points;
	private final BoundingBox bounds;
	private final Map<Long, Surface> surfaces = new ConcurrentHashMap<>();

	private VillageGround(List<Area> areas, List<Point> points, BoundingBox bounds) {
		this.areas = areas;
		this.points = points;
		this.bounds = bounds;
	}

	public static VillageGround around(StructureManager structures, ChunkPos chunk) {
		List<Area> areas = new ArrayList<>();
		List<Point> points = new ArrayList<>();
		for (StructureStart start : Game.startsAround(structures, chunk, structure -> structure.terrainAdaptation() == TerrainAdjustment.BEARD_THIN)) {
			if (start.getPieces().isEmpty() || !VillagePieces.isVillage(start.getPieces().getFirst())) {
				continue;
			}
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof PoolElementStructurePiece pooled && pooled.getElement() instanceof SinglePoolElement) {
					boolean house = VillagePieces.isRigid(pooled.getElement()) && VillagePieces.isHouse(pooled.getElement());
					areas.add(new Area(pooled.getBoundingBox(), house, pooled.getBoundingBox().minY() + pooled.getGroundLevelDelta()));
					if (!VillagePieces.isRigid(pooled.getElement())) {
						for (JigsawJunction junction : pooled.getJunctions()) {
							points.add(new Point(junction.getSourceX(), junction.getSourceZ(), junction.getSourceGroundY()));
						}
					}
				}
			}
		}
		if (areas.isEmpty()) {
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
		float margin = Math.max(0.0F, surface.distance() - FLAT_MARGIN);
		float bank = margin + margin * margin / BANK_STEEPENING;
		float center = y + 0.5F;
		float fillTop = surface.height() - bank;
		if (center < fillTop) {
			boolean drowned = y < WATER_LEVEL;
			boolean tooDeep = surface.height() - center > MAX_FILL_DEPTH;
			return drowned || tooDeep ? 0 : Math.min(1.0F, fillTop - center);
		}
		return -Math.clamp(center - surface.height() - bank, 0.0F, 1.0F);
	}

	private Surface cachedSurface(int x, int z) {
		return surfaces.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, key -> surfaceAt(x, z));
	}

	private Surface surfaceAt(int x, int z) {
		float nearest = REACH + ROUGHNESS;
		for (Area area : areas) {
			float distance = distance(area.box(), x, z);
			if (area.house() && distance == 0) {
				return new Surface(area.ground(), 0);
			}
			nearest = Math.min(nearest, distance);
		}
		if (nearest >= REACH + ROUGHNESS) {
			return Surface.UNTOUCHED;
		}
		double total = 0;
		double weights = 0;
		for (Point point : points) {
			double distance = Math.hypot(x - point.x(), z - point.z());
			double weight = 1.0 / (distance * distance * distance + 0.5);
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
		if (weights == 0) {
			return Surface.UNTOUCHED;
		}
		float ragged = nearest <= FLAT_MARGIN ? nearest : Math.max(FLAT_MARGIN, nearest + roughness(x, z));
		return new Surface((float) (total / weights), ragged);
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
