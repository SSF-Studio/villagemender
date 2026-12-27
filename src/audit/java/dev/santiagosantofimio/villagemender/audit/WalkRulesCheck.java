package dev.santiagosantofimio.villagemender.audit;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;

public final class WalkRulesCheck {
	private static final int END = 6;
	private static final int MIDDLE = 3;
	private static int failures;

	private static final class Lane implements BlockGetter {
		private final Map<BlockPos, BlockState> blocks = new HashMap<>();

		void set(int x, int y, BlockState state) {
			blocks.put(new BlockPos(x, y, 0), state);
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			return blocks.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Override
		public BlockEntity getBlockEntity(BlockPos pos) {
			return null;
		}

		@Override
		public int getHeight() {
			return 16;
		}

		@Override
		public int getMinY() {
			return 0;
		}
	}

	public static void main(String[] args) {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		BlockState stone = Blocks.STONE.defaultBlockState();
		expect("flat floor", true, 1, lane -> {
		});
		expect("one block step", true, 2, lane -> raise(lane, 1));
		expect("two block step", false, 3, lane -> raise(lane, 2));
		expect("stairs up two blocks", true, 3, lane -> {
			lane.set(MIDDLE - 1, 1, Blocks.COBBLESTONE_STAIRS.defaultBlockState());
			raise(lane, 2);
		});
		expect("closed door", true, 1, lane -> {
			lane.set(MIDDLE, 1, Blocks.OAK_DOOR.defaultBlockState());
			lane.set(MIDDLE, 2, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		});
		expect("fence in the way", false, 1, lane -> lane.set(MIDDLE, 1, Blocks.OAK_FENCE.defaultBlockState()));
		expect("fence gate", true, 1, lane -> lane.set(MIDDLE, 1, Blocks.OAK_FENCE_GATE.defaultBlockState()));
		expect("low ceiling", false, 1, lane -> lane.set(MIDDLE, 2, stone));
		expect("one block ditch", true, 1, lane -> {
			lane.set(MIDDLE, 0, Blocks.AIR.defaultBlockState());
		}, -1);
		expect("bottomless gap", false, 1, lane -> lane.set(MIDDLE, 0, Blocks.AIR.defaultBlockState()));
		expect("dirt path to grass", true, 1, lane -> lane.set(MIDDLE, 0, Blocks.DIRT_PATH.defaultBlockState()));
		expect("ladder up three blocks", true, 4, lane -> {
			raise(lane, 3);
			for (int y = 1; y <= 3; y++) {
				lane.set(MIDDLE - 1, y, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST));
			}
		});
		expect("ladder hanging one block above the floor", true, 4, lane -> {
			raise(lane, 3);
			for (int y = 2; y <= 3; y++) {
				lane.set(MIDDLE - 1, y, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST));
			}
		});
		expect("ladder hanging two blocks above the floor", false, 5, lane -> {
			raise(lane, 4);
			for (int y = 3; y <= 4; y++) {
				lane.set(MIDDLE - 1, y, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST));
			}
		});
		if (failures > 0) {
			throw new IllegalStateException(failures + " walk rule checks failed");
		}
		System.out.println("All walk rule checks passed");
	}

	private static void raise(Lane lane, int height) {
		for (int x = MIDDLE; x <= END; x++) {
			for (int y = 1; y <= height; y++) {
				lane.set(x, y, Blocks.STONE.defaultBlockState());
			}
		}
	}

	private static void expect(String name, boolean reachable, int endHeight, Consumer<Lane> build) {
		expect(name, reachable, endHeight, build, null);
	}

	private static void expect(String name, boolean reachable, int endHeight, Consumer<Lane> build, Integer ditchFloor) {
		Lane lane = new Lane();
		for (int x = 0; x <= END; x++) {
			lane.set(x, 0, Blocks.STONE.defaultBlockState());
		}
		build.accept(lane);
		if (ditchFloor != null) {
			lane.set(MIDDLE, ditchFloor, Blocks.STONE.defaultBlockState());
		}
		WalkGrid grid = new WalkGrid(lane, new BoundingBox(0, -1, 0, END, 10, 0));
		int start = nodeAt(grid, 0, 1);
		int end = nodeAt(grid, END, endHeight);
		boolean actual = start >= 0 && end >= 0 && grid.component(start) == grid.component(end);
		if (actual != reachable) {
			failures++;
			System.out.println("FAILED " + name + ": expected reachable=" + reachable + " but was " + actual);
		}
	}

	private static int nodeAt(WalkGrid grid, int x, double y) {
		for (int id : grid.column(x, 0)) {
			if (Math.abs(grid.node(id).y() - y) < 0.1) {
				return id;
			}
		}
		return -1;
	}
}
