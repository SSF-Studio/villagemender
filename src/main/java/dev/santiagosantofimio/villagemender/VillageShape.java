package dev.santiagosantofimio.villagemender;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;

public final class VillageShape {
	private static final int SURROUNDINGS = 24;

	private record Area(BoundingBox box, boolean house, int ground) {
	}

	private record Point(int x, int z, int ground) {
	}

	private final List<Area> areas = new ArrayList<>();
	private final List<Point> points = new ArrayList<>();
	private int lowest = Integer.MAX_VALUE;
	private int highest = Integer.MIN_VALUE;
	private GentleSlopes slopes;

	private VillageShape(StructureStart start) {
		for (StructurePiece piece : start.getPieces()) {
			if (!VillagePieces.isBuilt(piece) || !(piece instanceof PoolElementStructurePiece pooled)) {
				continue;
			}
			boolean house = VillagePieces.isHouse(pooled, start.getPieces().getFirst());
			int ground = pooled.getBoundingBox().minY() + pooled.getGroundLevelDelta();
			areas.add(new Area(pooled.getBoundingBox(), house, ground));
			if (house) {
				include(ground);
			}
			if (!VillagePieces.isRigid(pooled)) {
				for (JigsawJunction junction : pooled.getJunctions()) {
					points.add(new Point(junction.getSourceX(), junction.getSourceZ(), junction.getSourceGroundY()));
				}
			}
		}
		points.forEach(point -> include(point.ground()));
	}

	static VillageShape of(StructureStart start) {
		VillageShaped shaped = (VillageShaped) (Object) start;
		VillageShape shape = shaped.villagemender$shape();
		if (shape == null) {
			shape = new VillageShape(start);
			shaped.villagemender$rememberShape(shape);
		}
		return shape;
	}

	boolean hasGround() {
		return !points.isEmpty() || areas.stream().anyMatch(Area::house);
	}

	int lowest() {
		return lowest;
	}

	int highest() {
		return highest;
	}

	float distance(int x, int z) {
		float nearest = Float.POSITIVE_INFINITY;
		for (Area area : areas) {
			nearest = Math.min(nearest, distance(area.box(), x, z));
		}
		return nearest;
	}

	synchronized GentleSlopes slopes() {
		if (slopes == null) {
			BoundingBox box = BoundingBox.encapsulatingBoxes(areas.stream().map(Area::box).toList()).orElseThrow().inflatedBy(SURROUNDINGS);
			slopes = GentleSlopes.over(box, this::houseGround, this::groundAround);
		}
		return slopes;
	}

	private void include(int ground) {
		lowest = Math.min(lowest, ground);
		highest = Math.max(highest, ground);
	}

	private float groundAround(int x, int z) {
		return distance(x, z) > SURROUNDINGS ? Float.NaN : blendedGround(x, z);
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

	private static float distance(BoundingBox box, int x, int z) {
		int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
		int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
		return (float) Math.sqrt((double) dx * dx + dz * dz);
	}
}
