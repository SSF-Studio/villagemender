package dev.santiagosantofimio.villagemender;

import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class VillageGround {
	private static final float FLAT_MARGIN = 2.0F;
	private static final float FIRMNESS = 2.0F;
	private static final float REACH = 11.0F;
	private static final float ROUGHNESS = 1.6F;
	private static final int ROUGHNESS_SCALE = 5;
	private static final float BANK_STEEPENING = 6.0F;
	private static final int MAX_FILL_DEPTH = 24;
	private static final int CUT_HEIGHT = 48;
	private static final int UNCARVED_DEPTH = 12;
	private static final float UNCARVED_REACH = 8.0F;
	private static final int WATER_LEVEL = 63;
	private static final int CHUNK = 16;

	private record Surface(float height, float distance, boolean dry) {
		static final Surface UNTOUCHED = new Surface(0, REACH, false);
	}

	private final List<VillageShape> villages;
	private final BoundingBox bounds;
	private final NaturalLand land;
	private volatile Surface[] surfaces;

	private VillageGround(List<VillageShape> villages, BoundingBox bounds, NaturalLand land) {
		this.villages = villages;
		this.bounds = bounds;
		this.land = land;
	}

	public static VillageGround forShaping(StructureManager structures, ChunkPos chunk) {
		return Settings.get().shapeGround() ? around(structures, chunk) : null;
	}

	public static VillageGround forCarving(StructureManager structures, ChunkPos chunk) {
		return Settings.get().blockCavesUnderVillages() ? around(structures, chunk) : null;
	}

	private static VillageGround around(StructureManager structures, ChunkPos chunk) {
		List<VillageShape> villages = Villages.around(structures, chunk).stream()
			.map(VillageShape::of)
			.filter(VillageShape::hasGround)
			.toList();
		return villages.isEmpty() ? null : new VillageGround(villages, bounds(villages, chunk), NaturalLand.in(structures, chunk));
	}

	public BoundingBox bounds() {
		return bounds;
	}

	public boolean holdsUp(int x, int y, int z) {
		Surface surface = cachedSurface(x, z);
		return surface.distance() < UNCARVED_REACH && y >= surface.height() - UNCARVED_DEPTH;
	}

	public boolean shapes(int x, int z) {
		return cachedSurface(x, z).distance() < REACH;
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
		for (int dz = 0; dz < CHUNK; dz++) {
			for (int dx = 0; dx < CHUNK; dx++) {
				result[dz * CHUNK + dx] = surface(bounds.minX() + dx, bounds.minZ() + dz);
			}
		}
		return result;
	}

	private Surface surface(int x, int z) {
		VillageShape village = null;
		float nearest = REACH + ROUGHNESS;
		for (VillageShape candidate : villages) {
			float distance = candidate.distance(x, z);
			if (distance < nearest) {
				nearest = distance;
				village = candidate;
			}
		}
		if (village == null) {
			return Surface.UNTOUCHED;
		}
		float ragged = nearest <= FLAT_MARGIN ? nearest : Math.max(FLAT_MARGIN, nearest + roughness(x, z));
		return new Surface(village.slopes().height(x, z), ragged, isDry(village.slopes(), x, z));
	}

	private boolean isDry(GentleSlopes slopes, int x, int z) {
		return slopes.reachesBelow(WATER_LEVEL - 0.5F, x, z) || land != null && land.isAboveWater(x, z);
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

	private static BoundingBox bounds(List<VillageShape> villages, ChunkPos chunk) {
		int lowest = villages.stream().mapToInt(VillageShape::lowest).min().orElseThrow();
		int highest = villages.stream().mapToInt(VillageShape::highest).max().orElseThrow();
		return new BoundingBox(
			chunk.getMinBlockX(), lowest - MAX_FILL_DEPTH, chunk.getMinBlockZ(),
			chunk.getMaxBlockX(), highest + CUT_HEIGHT, chunk.getMaxBlockZ()
		);
	}
}
