package dev.santiagosantofimio.villagemender;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

final class Game {
	private Game() {
	}

	static List<StructureStart> startsAround(StructureManager structures, ChunkPos chunk, Predicate<Structure> wanted) {
		return structures.startsForStructure(chunk.x(), chunk.z(), wanted);
	}

	static String templatePath(SinglePoolElement element) {
		return element.getTemplateLocation().getPath();
	}
}
