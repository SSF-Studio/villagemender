package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageLakes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LakeFeature.class)
public abstract class LakeFeatureMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepLakesOut(
		WorldGenLevel level,
		ChunkGenerator generator,
		RandomSource random,
		BlockPos lake,
		CallbackInfoReturnable<Boolean> placed
	) {
		if (VillageLakes.floodsVillage(level, lake)) {
			placed.setReturnValue(false);
		}
	}
}
