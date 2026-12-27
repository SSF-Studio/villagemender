package dev.santiagosantofimio.villagemender;

import dev.santiagosantofimio.villagemender.mixin.StructureStartAccessor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

public final class VillageSite {
	private static final int GRID = 8;
	private static final int NODES_FROM_CENTER = 12;
	private static final int NODES = NODES_FROM_CENTER * 2 + 1;
	private static final float RISE_BETWEEN_NODES = 2.0F;
	private static final int FREE_RISE = 3;
	private static final int BLOCKS_PER_EXTRA_RISE = 8;
	private static final int SAMPLE_SPACING = 4;
	private static final int AROUND_CENTER = 16;
	private static final int STEEP_SIDES = 2;

	private final ChunkGenerator generator;
	private final LevelHeightAccessor heights;
	private final RandomState randomState;
	private final int centerX;
	private final int centerZ;
	private final int centerGround;
	private final int lowestGround;
	private final Map<Long, Integer> terrain = new HashMap<>();
	private final boolean followsTerrain;
	private float[] nodes;

	private VillageSite(ChunkGenerator generator, LevelHeightAccessor heights, RandomState randomState, PoolElementStructurePiece center) {
		this.generator = generator;
		this.heights = heights;
		this.randomState = randomState;
		this.centerX = center.getBoundingBox().getCenter().getX();
		this.centerZ = center.getBoundingBox().getCenter().getZ();
		this.centerGround = groundOf(center);
		this.lowestGround = generator.getSeaLevel() - 1;
		this.followsTerrain = steepSides() >= STEEP_SIDES;
	}

	public static VillageSite of(ChunkGenerator generator, LevelHeightAccessor heights, RandomState randomState, List<?> pieces) {
		if (!Settings.get().gentleLayout() || !Villages.isGenerating()) {
			return null;
		}
		VillageSite site = new VillageSite(generator, heights, randomState, (PoolElementStructurePiece) pieces.getFirst());
		Villages.layOut(site);
		return site;
	}

	static void clearDoorsteps(StructureStart start) {
		StructurePiece center = start.getPieces().getFirst();
		List<JigsawJunction> doorsteps = start.getPieces().stream()
			.filter(PoolElementStructurePiece.class::isInstance)
			.map(PoolElementStructurePiece.class::cast)
			.filter(piece -> piece != center && VillagePieces.isHouse(piece, center))
			.flatMap(house -> VillagePieces.streetJunction(house).stream())
			.toList();
		List<StructurePiece> kept = start.getPieces().stream()
			.filter(piece -> doorsteps.stream().noneMatch(doorstep -> blocks(piece, center, doorstep)))
			.toList();
		if (kept.size() < start.getPieces().size()) {
			((StructureStartAccessor) (Object) start).villagemender$keepPieces(new PiecesContainer(kept));
		}
	}

	private static boolean blocks(StructurePiece piece, StructurePiece center, JigsawJunction doorstep) {
		BoundingBox box = piece.getBoundingBox();
		return VillagePieces.isBuilt(piece)
			&& VillagePieces.isDecoration((PoolElementStructurePiece) piece, center)
			&& box.isInside(doorstep.getSourceX(), box.minY(), doorstep.getSourceZ());
	}

	void settleDecorations(StructureStart start) {
		VillageShape shape = VillageShape.of(start);
		if (!shape.hasGround()) {
			return;
		}
		for (StructurePiece piece : start.getPieces()) {
			if (piece instanceof PoolElementStructurePiece decoration && VillagePieces.isDecoration(decoration, start.getPieces().getFirst())) {
				VillagePieces.streetJunction(decoration).ifPresent(junction -> decoration.move(
					0,
					shape.slopes().lowestFreeHeight(decoration.getBoundingBox()) - ground(junction.getSourceX(), junction.getSourceZ()),
					0
				));
			}
		}
	}

	public int ground(int x, int z) {
		if (followsTerrain) {
			return terrain(x, z);
		}
		int column = Math.floorDiv(x, GRID) - firstNode(centerX);
		int row = Math.floorDiv(z, GRID) - firstNode(centerZ);
		float alongX = Math.floorMod(x, GRID) / (float) GRID;
		float alongZ = Math.floorMod(z, GRID) / (float) GRID;
		float near = node(column, row) + (node(column + 1, row) - node(column, row)) * alongX;
		float far = node(column, row + 1) + (node(column + 1, row + 1) - node(column, row + 1)) * alongX;
		return Math.max(lowestGround, Math.round(near + (far - near) * alongZ));
	}

	public boolean accepts(List<?> pieces, PoolElementStructurePiece source, StructurePoolElement element, BoundingBox box, int doorstep) {
		if (VillagePieces.isRigid(source) && isInside(source.getBoundingBox(), box)) {
			return true;
		}
		if (element instanceof FeaturePoolElement) {
			return isClearOfHouses(pieces, box);
		}
		if (!isHouse(element, box)) {
			return needsLittleEarthwork(box, this::ground);
		}
		int floor = VillagePieces.isRigid(source) ? groundOf(source) : doorstep;
		return isLevelWithHouses(pieces, floor, box) && needsLittleEarthwork(box, (x, z) -> floor);
	}

	private boolean needsLittleEarthwork(BoundingBox box, IntBinaryOperator ground) {
		for (int x : samples(box.minX(), box.maxX())) {
			for (int z : samples(box.minZ(), box.maxZ())) {
				if (Math.abs(terrain(x, z) - ground.applyAsInt(x, z)) > Settings.get().maxEarthwork()) {
					return false;
				}
			}
		}
		return true;
	}

	private int steepSides() {
		int steep = 0;
		for (int x = -AROUND_CENTER; x <= AROUND_CENTER; x += AROUND_CENTER) {
			for (int z = -AROUND_CENTER; z <= AROUND_CENTER; z += AROUND_CENTER) {
				if (Math.abs(terrain(centerX + x, centerZ + z) - centerGround) > Settings.get().maxEarthwork() && (x != 0 || z != 0)) {
					steep++;
				}
			}
		}
		return steep;
	}

	private static boolean isInside(BoundingBox outer, BoundingBox inner) {
		return outer.isInside(inner.getCenter().getX(), outer.minY(), inner.getCenter().getZ());
	}

	private float node(int column, int row) {
		if (nodes == null) {
			nodes = evenGround();
		}
		return nodes[Math.clamp(row, 0, NODES - 1) * NODES + Math.clamp(column, 0, NODES - 1)];
	}

	private float[] evenGround() {
		float[] ground = new float[NODES * NODES];
		for (int i = 0; i < ground.length; i++) {
			int x = (firstNode(centerX) + i % NODES) * GRID;
			int z = (firstNode(centerZ) + i / NODES) * GRID;
			int allowed = FREE_RISE + (int) Math.hypot(x - centerX, z - centerZ) / BLOCKS_PER_EXTRA_RISE;
			ground[i] = Math.clamp(terrain(x, z), centerGround - allowed, centerGround + allowed);
		}
		return GentleSlopes.soften(blurred(ground), NODES, RISE_BETWEEN_NODES);
	}

	private static float[] blurred(float[] ground) {
		float[] result = new float[ground.length];
		for (int i = 0; i < ground.length; i++) {
			float total = 0;
			int count = 0;
			for (int row = Math.max(0, i / NODES - 1); row <= Math.min(NODES - 1, i / NODES + 1); row++) {
				for (int column = Math.max(0, i % NODES - 1); column <= Math.min(NODES - 1, i % NODES + 1); column++) {
					total += ground[row * NODES + column];
					count++;
				}
			}
			result[i] = total / count;
		}
		return result;
	}

	private static int firstNode(int center) {
		return Math.floorDiv(center, GRID) - NODES_FROM_CENTER;
	}

	private static int groundOf(PoolElementStructurePiece piece) {
		return piece.getBoundingBox().minY() + piece.getGroundLevelDelta();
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

	private static boolean isHouse(StructurePoolElement element, BoundingBox box) {
		return element.getProjection() == StructureTemplatePool.Projection.RIGID && VillagePieces.isHouseSized(box);
	}

	private static boolean isLevelWithHouses(List<?> pieces, int ground, BoundingBox box) {
		return pieces.stream()
			.map(PoolElementStructurePiece.class::cast)
			.filter(piece -> VillagePieces.isHouse(piece, pieces.getFirst()))
			.allMatch(piece -> GentleSlopes.canJoin(
				Math.abs(groundOf(piece) - ground),
				gap(piece.getBoundingBox(), box)
			));
	}

	private static int gap(BoundingBox first, BoundingBox second) {
		int alongX = Math.max(first.minX() - second.maxX(), second.minX() - first.maxX()) - 1;
		int alongZ = Math.max(first.minZ() - second.maxZ(), second.minZ() - first.maxZ()) - 1;
		return Math.max(0, alongX) + Math.max(0, alongZ);
	}

	private static int[] samples(int from, int to) {
		int first = Math.round(from / (float) SAMPLE_SPACING);
		int last = Math.round(to / (float) SAMPLE_SPACING);
		int[] positions = new int[last - first + 1];
		for (int i = 0; i < positions.length; i++) {
			positions[i] = Math.clamp((first + i) * SAMPLE_SPACING, from, to);
		}
		return positions;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}
}
