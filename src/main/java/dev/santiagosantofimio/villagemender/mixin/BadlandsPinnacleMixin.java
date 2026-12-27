package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.VillageGround;
import dev.santiagosantofimio.villagemender.VillageNoise;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MaterialSystem.class)
public abstract class BadlandsPinnacleMixin {
	@WrapOperation(
		method = "buildSurface",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/material/MaterialSystem;erodedBadlandsExtension(Lnet/minecraft/world/level/chunk/BlockColumn;IIILnet/minecraft/world/level/LevelHeightAccessor;)V")
	)
	private void villagemender$keepPinnaclesOut(
		MaterialSystem system,
		BlockColumn column,
		int x,
		int z,
		int height,
		LevelHeightAccessor heights,
		Operation<Void> raise,
		@Local(argsOnly = true) NoiseChunk noiseChunk
	) {
		VillageGround ground = ((VillageNoise) noiseChunk).villagemender$shapedGround();
		if (ground == null || !ground.shapes(x, z)) {
			raise.call(system, column, x, z, height, heights);
		}
	}
}
