package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.VillageGround;
import dev.santiagosantofimio.villagemender.VillageNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MaterialSystem.class)
public abstract class FrozenOceanPinnacleMixin {
	@WrapOperation(
		method = "buildSurface",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/material/MaterialSystem;frozenOceanExtension(ILnet/minecraft/world/level/biome/Biome;Lnet/minecraft/world/level/chunk/BlockColumn;Lnet/minecraft/core/BlockPos$MutableBlockPos;III)V")
	)
	private void villagemender$keepIcePinnaclesOut(
		MaterialSystem system,
		int surface,
		Biome biome,
		BlockColumn column,
		BlockPos.MutableBlockPos position,
		int x,
		int z,
		int height,
		Operation<Void> raise,
		@Local(argsOnly = true) NoiseChunk noiseChunk
	) {
		VillageGround ground = ((VillageNoise) noiseChunk).villagemender$shapedGround();
		if (ground == null || !ground.shapes(x, z)) {
			raise.call(system, surface, biome, column, position, x, z, height);
		}
	}
}
