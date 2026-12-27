package dev.santiagosantofimio.villagemender;

import dev.santiagosantofimio.villagemender.mixin.StructureManagerAccessor;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Climate;

final class NaturalLand {
	private static final int CELL = 4;
	private static final int CELLS = 4;
	private static final int BLOCKS_PER_DEPTH = 128;
	private static final int SAMPLED_HEIGHT = 60;
	private static final float LOWEST_LAND = 61.0F;

	private final Climate.Sampler sampler;
	private final ChunkPos chunk;
	private final Boolean[] land = new Boolean[CELLS * CELLS];

	private NaturalLand(Climate.Sampler sampler, ChunkPos chunk) {
		this.sampler = sampler;
		this.chunk = chunk;
	}

	static NaturalLand in(StructureManager structures, ChunkPos chunk) {
		return ((StructureManagerAccessor) structures).villagemender$level() instanceof WorldGenRegion region
			? new NaturalLand(Game.climate(region.getLevel()), chunk)
			: null;
	}

	boolean isAboveWater(int x, int z) {
		int cell = (z - chunk.getMinBlockZ()) / CELL * CELLS + (x - chunk.getMinBlockX()) / CELL;
		if (land[cell] == null) {
			long depth = sampler.sample(x >> 2, SAMPLED_HEIGHT >> 2, z >> 2).depth();
			land[cell] = SAMPLED_HEIGHT + Climate.unquantizeCoord(depth) * BLOCKS_PER_DEPTH >= LOWEST_LAND;
		}
		return land[cell];
	}
}
