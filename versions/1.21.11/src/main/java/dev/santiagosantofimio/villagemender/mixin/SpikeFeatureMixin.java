package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageObstacles;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.IceSpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IceSpikeFeature.class)
public abstract class SpikeFeatureMixin {
	@Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepIceSpikesOut(FeaturePlaceContext<NoneFeatureConfiguration> context, CallbackInfoReturnable<Boolean> placed) {
		if (VillageObstacles.iceSpikeBlocksVillage(context.level(), context.origin())) {
			placed.setReturnValue(false);
		}
	}
}
