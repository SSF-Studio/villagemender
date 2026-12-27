package dev.santiagosantofimio.villagemender;

import dev.santiagosantofimio.villagemender.mixin.JigsawStructureAccessor;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

public final class Villages {
	private static final ThreadLocal<Boolean> GENERATING = ThreadLocal.withInitial(() -> false);
	private static final ThreadLocal<VillageSite> SITE = new ThreadLocal<>();

	private Villages() {
	}

	public static void beginGenerating(Structure structure, RegistryAccess registries) {
		SITE.remove();
		GENERATING.set(isVillage(structure, registries));
	}

	public static void endGenerating(StructureStart start) {
		VillageSite site = SITE.get();
		GENERATING.remove();
		SITE.remove();
		if (site == null || !start.isValid()) {
			return;
		}
		VillageSite.clearDoorsteps(start);
		if (Settings.get().shapeGround()) {
			site.settleDecorations(start);
		}
	}

	static void layOut(VillageSite site) {
		SITE.set(site);
	}

	static boolean isGenerating() {
		return GENERATING.get();
	}

	static List<StructureStart> around(StructureManager structures, ChunkPos chunk) {
		RegistryAccess registries = structures.registryAccess();
		return Game.startsAround(structures, chunk, structure -> isVillage(structure, registries));
	}

	static List<StructureStart> near(LevelReader level) {
		if (!(level instanceof WorldGenRegion region)) {
			return List.of();
		}
		StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
		return around(structures, region.getCenter());
	}

	private static boolean isVillage(Structure structure, RegistryAccess registries) {
		return structure.terrainAdaptation() == TerrainAdjustment.BEARD_THIN
			&& structure instanceof JigsawStructure
			&& ((JigsawStructureAccessor) structure).villagemender$projectStartToHeightmap().isPresent()
			&& Game.isVillage(structure, registries, Settings.get().moddedVillages());
	}
}
