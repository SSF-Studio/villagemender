package dev.santiagosantofimio.villagemender;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Terrain {
	private static final int SCAN_ABOVE_SURFACE = 8;
	private static final int SCAN_DEPTH = 96;
	private static final int HEADROOM = 3;

	private final BlockGetter blocks;
	private final BiConsumer<BlockPos, BlockState> writer;
	private final IntBinaryOperator surface;
	private final Map<Column, OptionalInt> groundCache = new HashMap<>();

	public Terrain(BlockGetter blocks, BiConsumer<BlockPos, BlockState> writer, IntBinaryOperator surface) {
		this.blocks = blocks;
		this.writer = writer;
		this.surface = surface;
	}

	OptionalInt originalGround(Column column) {
		OptionalInt cached = groundCache.get(column);
		if (cached == null) {
			cached = originalGround(column, Integer.MAX_VALUE);
			groundCache.put(column, cached);
		}
		return cached;
	}

	OptionalInt originalGround(Column column, int ceiling) {
		int top = Math.min(surface.applyAsInt(column.x(), column.z()) + SCAN_ABOVE_SURFACE, ceiling);
		for (int y = top; y > top - SCAN_DEPTH; y--) {
			if (!isGround(column.at(y))) {
				continue;
			}
			int original = y;
			while (VillageTheme.isFill(blocks.getBlockState(column.at(original - 1)))) {
				original--;
			}
			return OptionalInt.of(original);
		}
		return OptionalInt.empty();
	}

	boolean canRaise(Column column, int ground, int top, VillageTheme theme) {
		for (int y = ground; y <= top; y++) {
			BlockPos pos = column.at(y);
			BlockState state = blocks.getBlockState(pos);
			boolean earthwork = state.is(theme.fill()) || state.is(theme.road());
			if (state.hasBlockEntity() || y > ground && !isClearable(state, pos) && !earthwork) {
				return false;
			}
		}
		return true;
	}

	void raise(Column column, int ground, int top, BlockState surfaceBlock, VillageTheme theme) {
		for (int y = ground; y < top; y++) {
			writer.accept(column.at(y), theme.fill().defaultBlockState());
		}
		writer.accept(column.at(top), surfaceBlock);
		clearAbove(column, top);
	}

	void deck(Column column, int level, VillageTheme theme) {
		BlockPos pos = column.at(level);
		BlockState state = blocks.getBlockState(pos);
		if (!state.hasBlockEntity() && (isClearable(state, pos) || !state.getFluidState().isEmpty())) {
			writer.accept(pos, theme.deck());
			clearAbove(column, level);
		}
	}

	void ladder(Column column, int from, int to, Direction facing) {
		for (int y = from; y <= to; y++) {
			BlockPos pos = column.at(y);
			BlockState state = blocks.getBlockState(pos);
			if (state.hasBlockEntity() || !isClearable(state, pos)) {
				return;
			}
		}
		BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
		for (int y = from; y <= to; y++) {
			writer.accept(column.at(y), ladder);
		}
		clearAbove(column, to);
	}

	public void fillGapBelow(Column column, int floor, int maxDepth, BlockState material) {
		if (!blocks.getBlockState(column.at(floor - 1)).isAir()) {
			return;
		}
		for (int depth = 1; depth <= maxDepth; depth++) {
			if (isGround(column.at(floor - depth))) {
				for (int y = floor - depth + 1; y < floor; y++) {
					writer.accept(column.at(y), material);
				}
				return;
			}
		}
	}

	void pruneNaturalLeaves(BlockPos pos) {
		BlockState state = blocks.getBlockState(pos);
		if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)) {
			writer.accept(pos, Blocks.AIR.defaultBlockState());
		}
	}

	private void clearAbove(Column column, int top) {
		for (int y = top + 1; y <= top + HEADROOM; y++) {
			BlockPos pos = column.at(y);
			BlockState state = blocks.getBlockState(pos);
			if (!state.isAir() && !state.is(Blocks.LADDER) && state.getFluidState().isEmpty() && isClearable(state, pos)) {
				writer.accept(pos, Blocks.AIR.defaultBlockState());
			}
		}
	}

	private boolean isGround(BlockPos pos) {
		BlockState state = blocks.getBlockState(pos);
		if (!state.getFluidState().isEmpty()) {
			return true;
		}
		return !isGrowth(state) && !isAddedStructure(state) && !state.getCollisionShape(blocks, pos).isEmpty();
	}

	private boolean isClearable(BlockState state, BlockPos pos) {
		return state.getBlock() instanceof LeavesBlock || !state.hasBlockEntity() && state.getCollisionShape(blocks, pos).isEmpty();
	}

	private static boolean isAddedStructure(BlockState state) {
		return state.getBlock() instanceof LadderBlock || VillageTheme.isDeck(state);
	}

	private static boolean isGrowth(BlockState state) {
		return state.getBlock() instanceof LeavesBlock
			|| state.getBlock() instanceof CactusBlock
			|| state.getBlock() instanceof BambooStalkBlock
			|| state.getBlock() instanceof HugeMushroomBlock
			|| state.getBlock() instanceof RotatedPillarBlock && state.ignitedByLava();
	}
}
