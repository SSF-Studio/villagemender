package dev.santiagosantofimio.villagemender;

import java.util.Collection;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class Game {
	private Game() {
	}

	static int chunkX(ChunkPos chunk) {
		return chunk.x();
	}

	static int chunkZ(ChunkPos chunk) {
		return chunk.z();
	}

	static Collection<StructureStart> startsAt(WorldGenRegion region, int chunkX, int chunkZ, ResourceKey<Structure> key) {
		Structure structure = region.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(key);
		return region.getLevel().structureManager().forWorldGenRegion(region).startsForStructure(SectionPos.of(new ChunkPos(chunkX, chunkZ), 0), structure);
	}

	static StructureTemplateManager templates(ServerLevel level) {
		return level.getStructureManager();
	}

	static String templatePath(SinglePoolElement element) {
		return element.getTemplateLocation().getPath();
	}

	static StructureTemplate template(StructureTemplateManager templates, SinglePoolElement element) {
		return templates.getOrCreate(element.getTemplateLocation());
	}
}
