package dev.santiagosantofimio.villagemender;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

record VillageLayout(
	Set<Column> streets,
	Map<Column, Integer> anchors,
	List<BoundingBox> buildings,
	List<Entrance> entrances,
	Map<Column, Integer> floors,
	Map<Column, Integer> streetLimits
) {
	private static final int RAILING_DISTANCE = 2;
	private static final int DOORYARD = 2;
	private static final int ROOF_SEARCH = 5;
	private static final int ROOF_HEIGHT = 6;

	static VillageLayout of(StructureStart village, StructureTemplateManager templates, VillageTheme theme) {
		VillageLayout layout = new VillageLayout(new HashSet<>(), new HashMap<>(), new ArrayList<>(), new ArrayList<>(), new HashMap<>(), new HashMap<>());
		for (StructurePiece piece : village.getPieces()) {
			if (piece instanceof PoolElementStructurePiece pooled) {
				layout.add(pooled, templates, theme);
			}
		}
		layout.streets.removeIf(column -> layout.buildings.stream().anyMatch(box -> box.isInside(column.x(), box.minY(), column.z())));
		return layout;
	}

	private void add(PoolElementStructurePiece piece, StructureTemplateManager templates, VillageTheme theme) {
		boolean rigid = piece.getElement().getProjection() == StructureTemplatePool.Projection.RIGID;
		if (rigid) {
			buildings.add(piece.getBoundingBox());
		}
		if (!(piece.getElement() instanceof SinglePoolElement element)) {
			return;
		}
		String name = Game.templatePath(element);
		TemplateContents contents = TemplateContents.of(Game.template(templates, element));
		if (rigid) {
			contents.solid().keySet().stream()
				.filter(local -> local.getY() == 0)
				.map(local -> toWorld(piece, local))
				.forEach(floor -> floors.merge(Column.of(floor), floor.getY(), Math::min));
			contents.doors().forEach(door -> addEntrance(piece, contents, door));
			contents.doors().stream()
				.mapToInt(door -> toWorld(piece, door.position()).getY())
				.min()
				.ifPresent(doorway -> limitStreetsAround(piece.getBoundingBox(), doorway - 1));
		}
		if (name.contains("/town_centers/")) {
			List<BlockPos> paths = contents.blocksIn(theme.pathBlocks());
			int street = paths.stream().mapToInt(BlockPos::getY).min().orElse(0);
			paths.stream()
				.filter(local -> local.getY() == street)
				.map(local -> toWorld(piece, local))
				.forEach(path -> anchors.put(Column.of(path), path.getY()));
		} else if (name.contains("/streets/") || name.contains("/terminators/")) {
			contents.blocksIn(theme.pathBlocks()).forEach(local -> streets.add(Column.of(toWorld(piece, local))));
		}
	}

	private void limitStreetsAround(BoundingBox house, int doorstep) {
		for (int x = house.minX() - DOORYARD; x <= house.maxX() + DOORYARD; x++) {
			for (int z = house.minZ() - DOORYARD; z <= house.maxZ() + DOORYARD; z++) {
				streetLimits.merge(new Column(x, z), doorstep, Math::min);
			}
		}
	}

	private void addEntrance(PoolElementStructurePiece piece, TemplateContents contents, TemplateContents.Door door) {
		Direction outward = openSide(contents, door);
		for (int distance = 1; distance <= RAILING_DISTANCE; distance++) {
			if (contents.solid().containsKey(door.position().relative(outward, distance))) {
				return;
			}
		}
		int porchLength = 0;
		while (contents.solid().containsKey(door.position().relative(outward, porchLength + 1).below())) {
			porchLength++;
		}
		entrances.add(new Entrance(toWorld(piece, door.position()), piece.getRotation().rotate(outward), porchLength, piece.getBoundingBox()));
	}

	private static Direction openSide(TemplateContents contents, TemplateContents.Door door) {
		Direction behind = door.facing().getOpposite();
		return roofedCells(contents, door.position(), door.facing()) < roofedCells(contents, door.position(), behind)
			? door.facing()
			: behind;
	}

	private static long roofedCells(TemplateContents contents, BlockPos door, Direction direction) {
		return IntStream.rangeClosed(1, ROOF_SEARCH)
			.filter(distance -> IntStream.rangeClosed(2, ROOF_HEIGHT)
				.anyMatch(height -> contents.solid().containsKey(door.relative(direction, distance).above(height))))
			.count();
	}

	private static BlockPos toWorld(PoolElementStructurePiece piece, BlockPos local) {
		StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(piece.getRotation());
		return StructureTemplate.calculateRelativePosition(settings, local).offset(piece.getPosition());
	}
}
