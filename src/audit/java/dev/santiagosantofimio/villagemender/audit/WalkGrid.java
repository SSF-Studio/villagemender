package dev.santiagosantofimio.villagemender.audit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

final class WalkGrid {
	private static final double PLAYER_HEIGHT = 1.8;
	private static final double EYE_HEIGHT = 1.62;
	static final double MAX_JUMP = 1.25;
	private static final double FOOTPRINT_MIN = 0.2;
	private static final double FOOTPRINT_MAX = 0.8;
	private static final double EPSILON = 1.0E-4;
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	record Node(int x, double y, int z, boolean climbable) {
	}

	private final BlockGetter level;
	private final BoundingBox area;
	private final List<Node> nodes = new ArrayList<>();
	private final List<List<Integer>> columns = new ArrayList<>();
	private int[] components;

	WalkGrid(BlockGetter level, BoundingBox area) {
		this.level = level;
		this.area = area;
		for (int z = area.minZ(); z <= area.maxZ(); z++) {
			for (int x = area.minX(); x <= area.maxX(); x++) {
				columns.add(scanColumn(x, z));
			}
		}
		components = label(node -> true);
	}

	BoundingBox area() {
		return area;
	}

	Node node(int id) {
		return nodes.get(id);
	}

	int component(int id) {
		return components[id];
	}

	List<Integer> column(int x, int z) {
		if (x < area.minX() || x > area.maxX() || z < area.minZ() || z > area.maxZ()) {
			return List.of();
		}
		return columns.get((z - area.minZ()) * area.getXSpan() + x - area.minX());
	}

	BlockState support(int id) {
		Node node = nodes.get(id);
		return level.getBlockState(BlockPos.containing(node.x(), node.y() - EPSILON, node.z()));
	}

	int[] label(IntPredicate included) {
		int[] labels = new int[nodes.size()];
		Arrays.fill(labels, -1);
		int[] queue = new int[nodes.size()];
		int next = 0;
		for (int seed = 0; seed < nodes.size(); seed++) {
			if (labels[seed] >= 0 || !included.test(seed)) {
				continue;
			}
			int head = 0;
			int tail = 0;
			queue[tail++] = seed;
			labels[seed] = next;
			while (head < tail) {
				for (int neighbor : neighbors(queue[head++])) {
					if (labels[neighbor] < 0 && included.test(neighbor)) {
						labels[neighbor] = next;
						queue[tail++] = neighbor;
					}
				}
			}
			next++;
		}
		return labels;
	}

	private List<Integer> neighbors(int id) {
		Node from = nodes.get(id);
		List<Integer> result = new ArrayList<>(6);
		for (int other : column(from.x(), from.z())) {
			if (other != id && canClimb(from, nodes.get(other))) {
				result.add(other);
			}
		}
		for (int[] side : SIDES) {
			for (int other : column(from.x() + side[0], from.z() + side[1])) {
				if (canStep(from, nodes.get(other))) {
					result.add(other);
				}
			}
		}
		return result;
	}

	private boolean canClimb(Node first, Node second) {
		Node lower = first.y() <= second.y() ? first : second;
		Node upper = lower == first ? second : first;
		return (lower.climbable() || upper.climbable()) && upper.y() - lower.y() <= 1.0 + EPSILON;
	}

	private boolean canStep(Node first, Node second) {
		double rise = Math.abs(first.y() - second.y());
		if (rise > MAX_JUMP) {
			return false;
		}
		if (rise < EPSILON) {
			return true;
		}
		Node lower = first.y() < second.y() ? first : second;
		return isClear(lower.x(), lower.z(), lower.y(), Math.max(first.y(), second.y()) + PLAYER_HEIGHT);
	}

	private List<Integer> scanColumn(int x, int z) {
		List<Integer> ids = new ArrayList<>(2);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = area.minY(); y <= area.maxY(); y++) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (state.getBlock() instanceof LadderBlock) {
				addNode(ids, x, y, z, true);
			}
			double top = footprintTop(state, pos);
			if (top > 0) {
				addNode(ids, x, y + top, z, false);
			}
		}
		return ids;
	}

	private void addNode(List<Integer> ids, int x, double y, int z, boolean climbable) {
		if (!isClear(x, z, y, y + PLAYER_HEIGHT) || !isBreathable(x, z, y)) {
			return;
		}
		for (int id : ids) {
			Node existing = nodes.get(id);
			if (Math.abs(existing.y() - y) < EPSILON) {
				if (climbable) {
					nodes.set(id, new Node(x, existing.y(), z, true));
				}
				return;
			}
		}
		ids.add(nodes.size());
		nodes.add(new Node(x, y, z, climbable));
	}

	private double footprintTop(BlockState state, BlockPos pos) {
		double top = 0;
		if (isOpenable(state)) {
			return top;
		}
		for (AABB box : state.getCollisionShape(level, pos).toAabbs()) {
			if (overlapsFootprint(box)) {
				top = Math.max(top, box.maxY);
			}
		}
		return top;
	}

	private boolean isClear(int x, int z, double from, double to) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = (int) Math.floor(from) - 1; y <= (int) Math.floor(to); y++) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (isOpenable(state)) {
				continue;
			}
			for (AABB box : state.getCollisionShape(level, pos).toAabbs()) {
				if (overlapsFootprint(box) && y + box.maxY > from + EPSILON && y + box.minY < to - EPSILON) {
					return false;
				}
			}
		}
		return true;
	}

	private boolean isBreathable(int x, int z, double feet) {
		BlockPos head = BlockPos.containing(x, feet + EYE_HEIGHT, z);
		BlockPos legs = BlockPos.containing(x, feet + EPSILON, z);
		return level.getFluidState(head).isEmpty() && !level.getFluidState(legs).is(FluidTags.LAVA);
	}

	private static boolean overlapsFootprint(AABB box) {
		return box.maxX > FOOTPRINT_MIN && box.minX < FOOTPRINT_MAX && box.maxZ > FOOTPRINT_MIN && box.minZ < FOOTPRINT_MAX;
	}

	private static boolean isOpenable(BlockState state) {
		return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock;
	}
}
