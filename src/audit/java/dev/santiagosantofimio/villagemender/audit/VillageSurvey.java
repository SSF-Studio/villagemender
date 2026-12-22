package dev.santiagosantofimio.villagemender.audit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

final class VillageSurvey {
	private static final int SIDE_MARGIN = 16;
	private static final int HEIGHT_MARGIN = 32;

	record Entrance(BlockPos position, String template, boolean reachable, boolean treeInFront) {
	}

	record Column(int x, int z) {
		Column offset(Direction direction) {
			return new Column(x + direction.getStepX(), z + direction.getStepZ());
		}
	}

	record Step(BlockPos position, double rise) {
	}

	record Result(
		BlockPos center,
		boolean zombie,
		List<Entrance> entrances,
		Map<Column, Integer> streets,
		int isolatedStreetColumns,
		int obstructedStreetColumns,
		List<Step> impassableSteps,
		int unsupportedFloorColumns,
		int mainComponent,
		WalkGrid grid,
		List<Piece> pieces
	) {
		int impassableStreetSteps() {
			return impassableSteps.size();
		}

		List<String> piecesAround(BlockPos center, int reach) {
			BoundingBox around = new BoundingBox(center).inflatedBy(reach);
			return pieces.stream()
				.filter(piece -> piece.piece().getBoundingBox().intersects(around.minX(), around.minZ(), around.maxX(), around.maxZ()))
				.map(piece -> piece.template() + " " + piece.piece().getBoundingBox() + " ground " + (piece.piece().getBoundingBox().minY() + piece.piece().getGroundLevelDelta()))
				.toList();
		}

		long unreachableEntrances() {
			return entrances.stream().filter(entrance -> !entrance.reachable()).count();
		}
	}

	record Piece(PoolElementStructurePiece piece, SinglePoolElement element, String template) {
	}

	private record StreetSource(boolean followsTerrain, int expectedFloor) {
	}

	private final ServerLevel level;
	private final VillageTheme theme;
	private final List<Piece> pieces = new ArrayList<>();

	private VillageSurvey(ServerLevel level, StructureStart start, VillageTheme theme) {
		this.level = level;
		this.theme = theme;
		for (StructurePiece piece : start.getPieces()) {
			if (piece instanceof PoolElementStructurePiece pooled && pooled.getElement() instanceof SinglePoolElement element) {
				pieces.add(new Piece(pooled, element, element.getTemplateLocation().getPath()));
			}
		}
	}

	static Result of(ServerLevel level, StructureStart start, VillageTheme theme) {
		return new VillageSurvey(level, start, theme).run();
	}

	private Result run() {
		WalkGrid grid = new WalkGrid(level, loadArea());
		Map<Column, Double> ground = streetGround(grid.area());
		Map<Column, Integer> streets = new LinkedHashMap<>();
		ground.forEach((column, height) -> streets.put(column, nodeAt(grid, column, height)));
		int main = mainComponent(grid, streets);
		int isolated = (int) streets.values().stream().filter(id -> id >= 0 && grid.component(id) != main).count();
		int obstructed = (int) streets.values().stream().filter(id -> id < 0).count();
		return new Result(
			pieces.getFirst().piece().getBoundingBox().getCenter(),
			pieces.getFirst().template().contains("zombie"),
			entrances(grid, main),
			streets,
			isolated,
			obstructed,
			impassableSteps(ground),
			unsupportedFloorColumns(),
			main,
			grid,
			pieces
		);
	}

	private BoundingBox loadArea() {
		BoundingBox bounds = BoundingBox.encapsulatingBoxes(pieces.stream().map(piece -> piece.piece().getBoundingBox()).toList()).orElseThrow();
		BoundingBox area = new BoundingBox(
			bounds.minX() - SIDE_MARGIN,
			Math.max(level.getMinY(), bounds.minY() - HEIGHT_MARGIN),
			bounds.minZ() - SIDE_MARGIN,
			bounds.maxX() + SIDE_MARGIN,
			Math.min(level.getMaxY(), bounds.maxY() + HEIGHT_MARGIN),
			bounds.maxZ() + SIDE_MARGIN
		);
		for (int chunkX = area.minX() >> 4; chunkX <= area.maxX() >> 4; chunkX++) {
			for (int chunkZ = area.minZ() >> 4; chunkZ <= area.maxZ() >> 4; chunkZ++) {
				level.getChunk(chunkX, chunkZ);
			}
		}
		return area;
	}

	private Map<Column, StreetSource> streetSources() {
		Map<Column, StreetSource> sources = new LinkedHashMap<>();
		for (Piece piece : pieces) {
			boolean center = piece.template().contains("/town_centers/");
			if (!center && !piece.template().contains("/streets/") && !piece.template().contains("/terminators/")) {
				continue;
			}
			StructureTemplate template = level.getStructureTemplateManager().getOrCreate(piece.element().getTemplateLocation());
			StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(piece.piece().getRotation());
			BlockPos origin = piece.piece().getPosition();
			boolean followsTerrain = piece.element().getProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING;
			List<StructureTemplate.StructureBlockInfo> paths = new ArrayList<>();
			for (String name : theme.pathBlocks()) {
				Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(name));
				paths.addAll(template.filterBlocks(origin, settings, block));
				for (StructureTemplate.StructureBlockInfo jigsaw : template.filterBlocks(origin, settings, Blocks.JIGSAW)) {
					if (jigsaw.nbt() != null && jigsaw.nbt().getStringOr("final_state", "").startsWith(name)) {
						paths.add(jigsaw);
					}
				}
			}
			int lowest = paths.stream().mapToInt(path -> path.pos().getY()).min().orElse(0);
			for (StructureTemplate.StructureBlockInfo path : paths) {
				Column column = new Column(path.pos().getX(), path.pos().getZ());
				if (center ? path.pos().getY() == lowest : !insideBuilding(column)) {
					sources.put(column, new StreetSource(followsTerrain, path.pos().getY() + 1));
				}
			}
		}
		return sources;
	}

	private boolean insideBuilding(Column column) {
		return pieces.stream()
			.filter(piece -> piece.element().getProjection() == StructureTemplatePool.Projection.RIGID)
			.anyMatch(piece -> {
				BoundingBox box = piece.piece().getBoundingBox();
				return box.isInside(column.x(), box.minY(), column.z());
			});
	}

	private int unsupportedFloorColumns() {
		Set<BlockPos> unsupported = new HashSet<>();
		for (Piece piece : pieces) {
			if (piece.element().getProjection() != StructureTemplatePool.Projection.RIGID) {
				continue;
			}
			BoundingBox box = piece.piece().getBoundingBox();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.minY(), box.maxZ())) {
				if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.below()).isAir()) {
					unsupported.add(pos.immutable());
				}
			}
		}
		return unsupported.size();
	}

	private Map<Column, Double> streetGround(BoundingBox area) {
		Map<Column, Double> ground = new LinkedHashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		streetSources().forEach((column, source) -> {
			double best = Double.NaN;
			for (int y = area.maxY(); y >= area.minY(); y--) {
				BlockState state = level.getBlockState(pos.set(column.x(), y, column.z()));
				if (!isStreetSurface(state)) {
					continue;
				}
				double height = y + state.getCollisionShape(level, pos).max(Direction.Axis.Y);
				if (Double.isNaN(best) || Math.abs(height - source.expectedFloor()) < Math.abs(best - source.expectedFloor())) {
					best = height;
				}
				if (source.followsTerrain()) {
					best = height;
					break;
				}
			}
			if (!Double.isNaN(best)) {
				ground.put(column, best);
			}
		});
		return ground;
	}

	private static int nodeAt(WalkGrid grid, Column column, double height) {
		return grid.column(column.x(), column.z()).stream()
			.filter(id -> Math.abs(grid.node(id).y() - height) < 0.01)
			.findFirst()
			.orElse(-1);
	}

	private boolean isStreetSurface(BlockState state) {
		return state.is(theme.road()) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH)
			|| state.is(Blocks.OAK_PLANKS) || state.is(Blocks.ACACIA_PLANKS) || state.is(Blocks.SPRUCE_PLANKS)
			|| theme.pathBlocks().contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
	}

	private boolean hasLadder(Column low, double height, Direction along) {
		Direction side = along.getClockWise();
		return List.of(low, low.offset(side), low.offset(side.getOpposite())).stream()
			.anyMatch(column -> level.getBlockState(new BlockPos(column.x(), (int) Math.ceil(height), column.z())).is(Blocks.LADDER));
	}

	private List<Step> impassableSteps(Map<Column, Double> ground) {
		List<Step> steps = new ArrayList<>();
		for (Map.Entry<Column, Double> street : ground.entrySet()) {
			for (Direction direction : List.of(Direction.EAST, Direction.SOUTH)) {
				Double neighbor = ground.get(street.getKey().offset(direction));
				if (neighbor == null || Math.abs(neighbor - street.getValue()) <= WalkGrid.MAX_JUMP) {
					continue;
				}
				Column low = neighbor < street.getValue() ? street.getKey().offset(direction) : street.getKey();
				if (!hasLadder(low, Math.min(neighbor, street.getValue()), direction)) {
					steps.add(new Step(BlockPos.containing(low.x(), Math.min(neighbor, street.getValue()), low.z()), Math.abs(neighbor - street.getValue())));
				}
			}
		}
		return steps;
	}

	private int mainComponent(WalkGrid grid, Map<Column, Integer> streets) {
		BoundingBox center = pieces.getFirst().piece().getBoundingBox();
		List<Integer> centerNodes = streets.entrySet().stream()
			.filter(street -> center.isInside(street.getKey().x(), center.minY(), street.getKey().z()))
			.map(Map.Entry::getValue)
			.filter(id -> id >= 0)
			.toList();
		List<Integer> candidates = centerNodes.isEmpty() ? streets.values().stream().filter(id -> id >= 0).toList() : centerNodes;
		Map<Integer, Integer> counts = new HashMap<>();
		candidates.forEach(id -> counts.merge(grid.component(id), 1, Integer::sum));
		return counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(-1);
	}

	private boolean hasTreeInFront(BlockPos door) {
		Direction outward = level.getBlockState(door).getValue(DoorBlock.FACING).getOpposite();
		for (int distance = 1; distance <= 2; distance++) {
			BlockPos front = door.relative(outward, distance);
			if (level.getBlockState(front).getBlock() instanceof LeavesBlock || level.getBlockState(front.above()).getBlock() instanceof LeavesBlock) {
				return true;
			}
		}
		return false;
	}

	private List<Entrance> entrances(WalkGrid grid, int main) {
		Map<BlockPos, String> doors = new LinkedHashMap<>();
		for (Piece piece : pieces) {
			if (piece.element().getProjection() != StructureTemplatePool.Projection.RIGID) {
				continue;
			}
			BoundingBox box = piece.piece().getBoundingBox();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
					doors.putIfAbsent(pos.immutable(), piece.template());
				}
			}
		}
		List<Entrance> entrances = new ArrayList<>();
		Set<BlockPos> grouped = new HashSet<>();
		doors.forEach((position, template) -> {
			if (!grouped.add(position)) {
				return;
			}
			boolean reachable = false;
			ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(position));
			while (!queue.isEmpty()) {
				BlockPos door = queue.poll();
				reachable |= grid.column(door.getX(), door.getZ()).stream()
					.anyMatch(id -> Math.abs(grid.node(id).y() - door.getY()) < 0.6 && grid.component(id) == main);
				for (Direction direction : Direction.Plane.HORIZONTAL) {
					BlockPos next = door.relative(direction);
					if (doors.containsKey(next) && grouped.add(next)) {
						queue.add(next);
					}
				}
			}
			entrances.add(new Entrance(position, template, reachable, hasTreeInFront(position)));
		});
		return entrances;
	}
}
