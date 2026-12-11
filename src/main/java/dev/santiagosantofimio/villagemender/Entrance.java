package dev.santiagosantofimio.villagemender;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public record Entrance(BlockPos door, Direction outward, int porchLength, BoundingBox house) {
	Column front(int distance) {
		return Column.of(door.relative(outward, distance));
	}
}
