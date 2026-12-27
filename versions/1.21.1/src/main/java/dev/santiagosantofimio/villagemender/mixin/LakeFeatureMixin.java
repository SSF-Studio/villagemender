package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageLakes;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LakeFeature.class)
public abstract class LakeFeatureMixin {
	@Unique
	private static final int LAKE_CENTER = 8;

	@Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepLakesOut(FeaturePlaceContext<LakeFeature.Configuration> context, CallbackInfoReturnable<Boolean> placed) {
		if (VillageLakes.floodsVillage(context.level(), context.origin().offset(LAKE_CENTER, 0, LAKE_CENTER))) {
			placed.setReturnValue(false);
		}
	}
}
