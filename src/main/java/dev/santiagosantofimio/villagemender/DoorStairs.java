package dev.santiagosantofimio.villagemender;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class DoorStairs {
	public static final int MAX_STEPS = 8;

	private record Step(Column column, int height) {
	}

	private final Terrain terrain;
	private final VillageTheme theme;
	private final StreetRamps ramps;
	private final List<BoundingBox> buildings;

	public DoorStairs(Terrain terrain, VillageTheme theme, StreetRamps ramps, List<BoundingBox> buildings) {
		this.terrain = terrain;
		this.theme = theme;
		this.ramps = ramps;
		this.buildings = buildings;
	}

	public void build(Entrance entrance, Predicate<Column> selected) {
		boolean reachesSelection = IntStream.rangeClosed(1, MAX_STEPS)
			.anyMatch(step -> selected.test(entrance.front(entrance.porchLength() + step)));
		if (!reachesSelection) {
			return;
		}
		BlockState stairs = theme.stairs().defaultBlockState().setValue(StairBlock.FACING, entrance.outward().getOpposite());
		for (Step step : plan(entrance)) {
			if (!selected.test(step.column())) {
				continue;
			}
			OptionalInt ground = terrain.originalGround(step.column(), entrance.door().getY());
			if (ground.isPresent() && terrain.canRaise(step.column(), ground.getAsInt(), step.height(), theme)) {
				terrain.raise(step.column(), ground.getAsInt(), step.height(), stairs, theme);
			}
		}
	}

	private List<Step> plan(Entrance entrance) {
		int floor = entrance.door().getY() - 1;
		List<Step> steps = new ArrayList<>();
		for (int distance = 1; distance <= MAX_STEPS; distance++) {
			Column column = entrance.front(entrance.porchLength() + distance);
			if (isAnotherBuilding(column, entrance.house())) {
				break;
			}
			OptionalInt ground = ramps.finalHeight(column, entrance.door().getY());
			if (ground.isEmpty()) {
				break;
			}
			if (ground.getAsInt() >= floor - 1) {
				return ground.getAsInt() <= floor + 1 ? steps : List.of();
			}
			floor--;
			steps.add(new Step(column, floor));
		}
		return List.of();
	}

	private boolean isAnotherBuilding(Column column, BoundingBox house) {
		return buildings.stream().anyMatch(box -> !box.equals(house) && box.isInside(column.x(), box.minY(), column.z()));
	}
}
