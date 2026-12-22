package dev.santiagosantofimio.villagemender;

import dev.santiagosantofimio.villagemender.mixin.JigsawStructureAccessor;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

public final class Villages {
	private static final ThreadLocal<Boolean> GENERATING = ThreadLocal.withInitial(() -> false);

	private Villages() {
	}

	public static void beginGenerating(Structure structure, RegistryAccess registries) {
		GENERATING.set(isVillage(structure, registries));
	}

	public static void endGenerating() {
		GENERATING.remove();
	}

	static boolean isGenerating() {
		return GENERATING.get();
	}

	static List<StructureStart> around(StructureManager structures, ChunkPos chunk) {
		RegistryAccess registries = structures.registryAccess();
		return Game.startsAround(structures, chunk, structure -> isVillage(structure, registries));
	}

	private static boolean isVillage(Structure structure, RegistryAccess registries) {
		return structure.terrainAdaptation() == TerrainAdjustment.BEARD_THIN
			&& structure instanceof JigsawStructure
			&& ((JigsawStructureAccessor) structure).villagemender$projectStartToHeightmap().isPresent()
			&& Game.isVillage(structure, registries, Settings.get().moddedVillages());
	}
}
