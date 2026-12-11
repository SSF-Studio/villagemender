package dev.santiagosantofimio.villagemender;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Direction;

public final class StreetRamps {
	public static final int MAX_RISE = 8;
	public static final int BRIDGE_REACH = 8;
	public static final int BRIDGE_DEPTH = 4;
	public static final int MAX_LADDER = 48;
	private static final int BRIDGE_HEADROOM = 3;

	private final Terrain terrain;
	private final VillageTheme theme;
	private final Set<Column> streets;
	private final Map<Column, Integer> anchors;
	private final Map<Column, Integer> limits;
	private final Map<Column, OptionalInt> bridgeCache = new HashMap<>();
	private final Map<Column, OptionalInt> heightCache = new HashMap<>();

	public StreetRamps(Terrain terrain, VillageTheme theme, Set<Column> streets, Map<Column, Integer> anchors, Map<Column, Integer> limits) {
		this.terrain = terrain;
		this.theme = theme;
		this.streets = streets;
		this.anchors = anchors;
		this.limits = limits;
	}

	public void raise(Predicate<Column> selected) {
		inOrder(selected).forEach(column -> {
			OptionalInt bridge = bridgeLevel(column);
			if (bridge.isPresent()) {
				terrain.deck(column, bridge.getAsInt(), theme);
			} else {
				raiseColumn(column);
			}
		});
	}

	public void addLadders(Predicate<Column> selected) {
		inOrder(selected).forEach(this::addLadder);
	}

	OptionalInt finalHeight(Column column, int ceiling) {
		if (!streets.contains(column) && !anchors.containsKey(column)) {
			return terrain.originalGround(column, ceiling);
		}
		return streetHeight(column);
	}

	private List<Column> inOrder(Predicate<Column> selected) {
		return streets.stream()
			.filter(selected)
			.sorted(Comparator.comparingInt(Column::x).thenComparingInt(Column::z))
			.toList();
	}

	private boolean isStreet(Column column) {
		return streets.contains(column) || anchors.containsKey(column);
	}

	private OptionalInt groundLevel(Column column) {
		Integer anchor = anchors.get(column);
		return anchor != null ? OptionalInt.of(anchor) : terrain.originalGround(column);
	}

	private OptionalInt bridgeLevel(Column column) {
		OptionalInt cached = bridgeCache.get(column);
		if (cached == null) {
			cached = findBridgeLevel(column);
			bridgeCache.put(column, cached);
		}
		return cached;
	}

	private OptionalInt findBridgeLevel(Column column) {
		OptionalInt ground = groundLevel(column);
		if (anchors.containsKey(column) || ground.isEmpty()) {
			return OptionalInt.empty();
		}
		int level = Math.max(
			Math.min(bank(column, Direction.WEST), bank(column, Direction.EAST)),
			Math.min(bank(column, Direction.NORTH), bank(column, Direction.SOUTH))
		);
		if (level == Integer.MIN_VALUE || level - ground.getAsInt() < BRIDGE_DEPTH || coversEntrance(column, level)) {
			return OptionalInt.empty();
		}
		return OptionalInt.of(level);
	}

	private boolean coversEntrance(Column column, int level) {
		Integer limit = limits.get(column);
		return limit != null && level > limit && level - limit < BRIDGE_HEADROOM;
	}

	private int bank(Column origin, Direction direction) {
		int highest = Integer.MIN_VALUE;
		Column column = origin;
		for (int distance = 1; distance <= BRIDGE_REACH; distance++) {
			column = column.offset(direction);
			if (!isStreet(column)) {
				break;
			}
			highest = Math.max(highest, groundLevel(column).orElse(Integer.MIN_VALUE));
		}
		return highest;
	}

	private OptionalInt streetHeight(Column column) {
		OptionalInt cached = heightCache.get(column);
		if (cached == null) {
			OptionalInt bridge = bridgeLevel(column);
			OptionalInt ground = groundLevel(column);
			if (bridge.isPresent()) {
				cached = bridge;
			} else if (anchors.containsKey(column) || ground.isEmpty()) {
				cached = ground;
			} else {
				int target = Math.min(targetHeight(column, ground.getAsInt()), limits.getOrDefault(column, Integer.MAX_VALUE));
				cached = OptionalInt.of(Math.max(ground.getAsInt(), target));
			}
			heightCache.put(column, cached);
		}
		return cached;
	}

	private void raiseColumn(Column column) {
		OptionalInt ground = terrain.originalGround(column);
		if (ground.isEmpty()) {
			return;
		}
		int target = streetHeight(column).orElse(ground.getAsInt());
		if (target > ground.getAsInt() && terrain.canRaise(column, ground.getAsInt(), target, theme)) {
			terrain.raise(column, ground.getAsInt(), target, theme.road().defaultBlockState(), theme);
		}
	}

	private int targetHeight(Column origin, int ground) {
		int target = ground;
		Set<Column> visited = new HashSet<>();
		visited.add(origin);
		ArrayDeque<Column> frontier = new ArrayDeque<>();
		frontier.add(origin);
		for (int distance = 1; distance < MAX_RISE && !frontier.isEmpty(); distance++) {
			for (int remaining = frontier.size(); remaining > 0; remaining--) {
				Column column = frontier.poll();
				for (Direction direction : Direction.Plane.HORIZONTAL) {
					Column next = column.offset(direction);
					if (!isStreet(next) || !visited.add(next)) {
						continue;
					}
					frontier.add(next);
					OptionalInt height = groundLevel(next);
					if (height.isPresent() && height.getAsInt() - ground <= MAX_RISE) {
						target = Math.max(target, height.getAsInt() - distance);
					}
				}
			}
		}
		return target;
	}

	private void addLadder(Column low) {
		if (bridgeLevel(low).isPresent()) {
			return;
		}
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			Column high = low.offset(direction);
			if (!needsLadder(low, high)) {
				continue;
			}
			Direction along = direction.getCounterClockWise();
			if (needsLadder(low.offset(along), high.offset(along))) {
				continue;
			}
			terrain.ladder(low, streetHeight(low).getAsInt() + 1, streetHeight(high).getAsInt(), direction.getOpposite());
			return;
		}
	}

	private boolean needsLadder(Column low, Column high) {
		if (!streets.contains(low) || !isStreet(high) || bridgeLevel(low).isPresent() || bridgeLevel(high).isPresent()) {
			return false;
		}
		OptionalInt bottom = streetHeight(low);
		OptionalInt top = streetHeight(high);
		if (bottom.isEmpty() || top.isEmpty()) {
			return false;
		}
		int rise = top.getAsInt() - bottom.getAsInt();
		return rise >= 2 && rise <= MAX_LADDER;
	}
}
