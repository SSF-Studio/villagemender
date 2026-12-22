package dev.santiagosantofimio.villagemender;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class Game {
	private Game() {
	}

	static List<StructureStart> startsAround(StructureManager structures, ChunkPos chunk, Predicate<Structure> wanted) {
		return structures.startsForStructure(chunk.x(), chunk.z(), wanted);
	}

	static boolean isVillage(Structure structure, RegistryAccess registries, boolean modded) {
		Registry<Structure> known = registries.lookupOrThrow(Registries.STRUCTURE);
		return known.wrapAsHolder(structure).is(StructureTags.VILLAGE)
			&& (modded || String.valueOf(known.getKey(structure)).startsWith("minecraft:"));
	}
}
