package dev.santiagosantofimio.villagemender.audit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

final class VillageFaults {
	private static final int REACH = 8;
	private static final int SAME_PLACE = 5;
	private static final int SLICE_REACH = 4;

	private VillageFaults() {
	}

	static void write(ServerLevel level, VillageSurvey.Result village, String name, Path file) throws IOException {
		StringBuilder text = new StringBuilder();
		village.entrances().stream().filter(entrance -> !entrance.reachable())
			.forEach(entrance -> {
				describe(level, village, name + " entrance " + entrance.template(), entrance.position(), text);
				slices(level, entrance.position(), text);
			});
		List<BlockPos> described = new ArrayList<>();
		for (VillageSurvey.Step step : village.impassableSteps()) {
			if (described.stream().allMatch(known -> known.distManhattan(step.position()) > SAME_PLACE)) {
				described.add(step.position());
				describe(level, village, String.format(Locale.ROOT, "%s step %.2f", name, step.rise()), step.position(), text);
			}
		}
		Files.writeString(file, text.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
	}

	private static void slices(ServerLevel level, BlockPos door, StringBuilder text) {
		for (int dy = -1; dy <= 2; dy++) {
			text.append("   layer ").append(dy).append(' ').append(level.getBlockState(door)).append('\n');
			for (int dz = -SLICE_REACH; dz <= SLICE_REACH; dz++) {
				for (int dx = -SLICE_REACH; dx <= SLICE_REACH; dx++) {
					String block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(door.offset(dx, dy, dz)).getBlock()).getPath();
					text.append(String.format(Locale.ROOT, " %-14s", block.substring(0, Math.min(14, block.length()))));
				}
				text.append('\n');
			}
		}
	}

	private static void describe(ServerLevel level, VillageSurvey.Result village, String title, BlockPos center, StringBuilder text) {
		text.append("== ").append(title).append(" at ").append(center.toShortString()).append('\n');
		village.piecesAround(center, REACH).forEach(piece -> text.append("   ").append(piece).append('\n'));
		for (int z = center.getZ() - REACH; z <= center.getZ() + REACH; z++) {
			for (int x = center.getX() - REACH; x <= center.getX() + REACH; x++) {
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
				String block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(x, y, z)).getBlock()).getPath();
				boolean middle = x == center.getX() && z == center.getZ();
				text.append(String.format(Locale.ROOT, "%s%4d%-5s", middle ? "*" : " ", y + 1 - center.getY(), block.substring(0, Math.min(5, block.length()))));
			}
			text.append('\n');
		}
	}
}
