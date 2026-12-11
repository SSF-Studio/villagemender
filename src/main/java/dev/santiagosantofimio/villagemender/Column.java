package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record Column(int x, int z) {
	public static Column of(BlockPos pos) {
		return new Column(pos.getX(), pos.getZ());
	}

	public Column offset(Direction direction) {
		return new Column(x + direction.getStepX(), z + direction.getStepZ());
	}

	public BlockPos at(int y) {
		return new BlockPos(x, y, z);
	}
}
