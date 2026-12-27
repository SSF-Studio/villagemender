package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.VillageStreets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FoliagePlacer.class)
public abstract class FoliagePlacerMixin {
	@Inject(method = "tryPlaceLeaf", at = @At("HEAD"), cancellable = true)
	private static void villagemender$trimOverStreets(
		CallbackInfoReturnable<Boolean> placed,
		@Local(argsOnly = true) LevelSimulatedReader level,
		@Local(argsOnly = true) BlockPos leaf
	) {
		if (VillageStreets.hangsOverStreet(level, leaf)) {
			placed.setReturnValue(false);
		}
	}
}
