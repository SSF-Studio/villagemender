package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageTrees;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TreeFeature.class)
public abstract class TreeFeatureMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepHousesClear(
		WorldGenLevel level,
		ChunkGenerator generator,
		RandomSource random,
		BlockPos trunk,
		CallbackInfoReturnable<Boolean> placed
	) {
		if (VillageTrees.crowdsHouse(level, trunk)) {
			placed.setReturnValue(false);
		}
	}
}
