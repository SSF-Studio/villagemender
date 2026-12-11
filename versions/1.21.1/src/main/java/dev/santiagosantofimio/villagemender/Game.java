package dev.santiagosantofimio.villagemender;

import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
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
		return chunk.x;
	}

	static int chunkZ(ChunkPos chunk) {
		return chunk.z;
	}

	static Collection<StructureStart> startsAt(WorldGenRegion region, int chunkX, int chunkZ, ResourceKey<Structure> key) {
		Structure structure = region.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(key);
		return region.getLevel().structureManager().forWorldGenRegion(region).startsForStructure(SectionPos.of(new ChunkPos(chunkX, chunkZ), 0), structure);
	}

	static StructureTemplateManager templates(ServerLevel level) {
		return level.getStructureManager();
	}

	private static final Pattern TEMPLATE_NAME = Pattern.compile("Left\\[([^\\]]+)]");

	static String templatePath(SinglePoolElement element) {
		return location(element).getPath();
	}

	static StructureTemplate template(StructureTemplateManager templates, SinglePoolElement element) {
		return templates.getOrCreate(location(element));
	}

	private static ResourceLocation location(SinglePoolElement element) {
		Matcher name = TEMPLATE_NAME.matcher(element.toString());
		if (!name.find()) {
			throw new IllegalStateException("Village piece without a template name: " + element);
		}
		return ResourceLocation.parse(name.group(1));
	}
}
