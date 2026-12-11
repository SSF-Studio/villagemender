package dev.santiagosantofimio.villagemender;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class VillageRepairFeature implements Feature {
	private static final VillageRepairFeature INSTANCE = new VillageRepairFeature();
	public static final MapCodec<VillageRepairFeature> CODEC = MapCodec.unit(INSTANCE);

	private VillageRepairFeature() {
	}

	@Override
	public MapCodec<VillageRepairFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		return VillageRepair.run(level);
	}
}
