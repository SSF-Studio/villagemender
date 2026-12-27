package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageObstacles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.DesertWellFeature;
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.IcebergFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConfiguredFeature.class)
public abstract class VillageFeaturesMixin {
	@Shadow
	@Final
	private Feature<?> feature;
	@Shadow
	@Final
	private FeatureConfiguration config;

	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepVillagesClear(
		WorldGenLevel level,
		ChunkGenerator generator,
		RandomSource random,
		BlockPos pos,
		CallbackInfoReturnable<Boolean> placed
	) {
		int reach = villagemender$reach();
		if (reach > 0 && VillageObstacles.blocksVillage(level, pos, reach)) {
			placed.setReturnValue(false);
		}
	}

	@Unique
	private int villagemender$reach() {
		if (config instanceof TreeConfiguration tree) {
			return tree.rootPlacer.isPresent() ? VillageObstacles.ROOTS_REACH : 0;
		}
		return switch (feature) {
			case IcebergFeature iceberg -> VillageObstacles.ICEBERG_REACH;
			case FallenTreeFeature log -> VillageObstacles.FALLEN_TREE_REACH;
			case DesertWellFeature well -> VillageObstacles.WELL_REACH;
			case AbstractHugeMushroomFeature mushroom -> VillageObstacles.MUSHROOM_REACH;
			default -> 0;
		};
	}
}
