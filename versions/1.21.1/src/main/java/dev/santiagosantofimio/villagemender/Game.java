package dev.santiagosantofimio.villagemender;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

final class Game {
	private static final Pattern TEMPLATE_NAME = Pattern.compile("Left\\[[^:\\]]+:([^\\]]+)]");

	private Game() {
	}

	static List<StructureStart> startsAround(StructureManager structures, ChunkPos chunk, Predicate<Structure> wanted) {
		return structures.startsForStructure(chunk, wanted);
	}

	static String templatePath(SinglePoolElement element) {
		Matcher name = TEMPLATE_NAME.matcher(element.toString());
		return name.find() ? name.group(1) : "";
	}
}
