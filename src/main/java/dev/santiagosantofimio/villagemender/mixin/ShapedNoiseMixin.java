package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.VillageGround;
import dev.santiagosantofimio.villagemender.VillageNoise;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class ShapedNoiseMixin {
	@ModifyReturnValue(method = "createNoiseChunk", at = @At("RETURN"))
	private NoiseChunk villagemender$rememberShapedGround(
		NoiseChunk noiseChunk,
		@Local(argsOnly = true) ChunkAccess chunk,
		@Local(argsOnly = true) StructureManager structures
	) {
		((VillageNoise) noiseChunk).villagemender$rememberShapedGround(VillageGround.forShaping(structures, chunk.getPos()));
		return noiseChunk;
	}
}
