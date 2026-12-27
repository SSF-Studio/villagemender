package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.santiagosantofimio.villagemender.VillageObstacles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.IcebergFeature;
import net.minecraft.world.level.levelgen.feature.OverlayFeature;
import net.minecraft.world.level.levelgen.feature.RootSystemFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FeaturePlacer.class)
public abstract class VillageFeaturesMixin {
	@WrapOperation(
		method = "place(Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Z)Z",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/Feature;place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z")
	)
	private boolean villagemender$keepVillagesClear(
		Feature feature,
		WorldGenLevel level,
		ChunkGenerator generator,
		RandomSource random,
		BlockPos pos,
		Operation<Boolean> place
	) {
		int reach = villagemender$reach(feature);
		return (reach == 0 || !VillageObstacles.blocksVillage(level, pos, reach)) && place.call(feature, level, generator, random, pos);
	}

	@Unique
	private static int villagemender$reach(Feature feature) {
		return switch (feature) {
			case IcebergFeature iceberg -> VillageObstacles.ICEBERG_REACH;
			case FallenTreeFeature log -> VillageObstacles.FALLEN_TREE_REACH;
			case RootSystemFeature spring -> VillageObstacles.SPRING_REACH;
			case OverlayFeature well -> VillageObstacles.WELL_REACH;
			case AbstractHugeMushroomFeature mushroom -> VillageObstacles.MUSHROOM_REACH;
			case TreeFeature tree when tree.rootPlacer().isPresent() -> VillageObstacles.ROOTS_REACH;
			default -> 0;
		};
	}
}
