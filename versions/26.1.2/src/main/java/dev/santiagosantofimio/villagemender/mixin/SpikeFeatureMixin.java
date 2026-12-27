package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageObstacles;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpikeFeature.class)
public abstract class SpikeFeatureMixin {
	@Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z", at = @At("HEAD"), cancellable = true)
	private void villagemender$keepIceSpikesOut(FeaturePlaceContext<SpikeConfiguration> context, CallbackInfoReturnable<Boolean> placed) {
		if (VillageObstacles.iceSpikeBlocksVillage(context.level(), context.origin())) {
			placed.setReturnValue(false);
		}
	}
}
