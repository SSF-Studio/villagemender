package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageObstacles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpikeFeature.class)
public abstract class SpikeFeatureMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepIceSpikesOut(
		WorldGenLevel level,
		ChunkGenerator generator,
		RandomSource random,
		BlockPos spike,
		CallbackInfoReturnable<Boolean> placed
	) {
		if (VillageObstacles.iceSpikeBlocksVillage(level, spike)) {
			placed.setReturnValue(false);
		}
	}
}
