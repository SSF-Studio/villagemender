package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageObstacles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.BlockBlobFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBlobFeature.class)
public abstract class BlockBlobFeatureMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepBouldersOut(
		WorldGenLevel level,
		ChunkGenerator generator,
		RandomSource random,
		BlockPos boulder,
		CallbackInfoReturnable<Boolean> placed
	) {
		if (VillageObstacles.boulderBlocksVillage(level, boulder)) {
			placed.setReturnValue(false);
		}
	}
}
