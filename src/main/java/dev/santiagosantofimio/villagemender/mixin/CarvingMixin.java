package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.santiagosantofimio.villagemender.GroundKeeper;
import dev.santiagosantofimio.villagemender.VillageGround;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class CarvingMixin {
	@ModifyReturnValue(method = "createNoiseChunk", at = @At("RETURN"))
	private NoiseChunk villagemender$rememberVillageGround(
		NoiseChunk noiseChunk,
		ChunkAccess chunk,
		StructureManager structures,
		Blender blender,
		RandomState randomState,
		NoiseSettings settings
	) {
		((GroundKeeper) noiseChunk).villagemender$keep(VillageGround.forCarving(structures, chunk.getPos()));
		return noiseChunk;
	}

	@WrapOperation(
		method = "generateCarvers",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseBasedChunkGenerator;applyCarvingMask(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/chunk/CarvingMask;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/material/rule/MaterialRule;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/NoiseChunk;Ljava/util/function/Function;Lnet/minecraft/world/level/chunk/CarvingMask$Filter;)V")
	)
	private void villagemender$keepRavinesOutOfVillages(
		NoiseBasedChunkGenerator generator,
		ChunkAccess chunk,
		CarvingMask mask,
		RandomState randomState,
		MaterialRule materialRule,
		WorldGenerationContext context,
		NoiseChunk noiseChunk,
		Function<BlockPos, Holder<Biome>> biomes,
		CarvingMask.Filter filter,
		Operation<Void> carve
	) {
		VillageGround ground = ((GroundKeeper) noiseChunk).villagemender$ground();
		CarvingMask.Filter allowed = filter;
		if (ground != null) {
			ChunkPos position = chunk.getPos();
			allowed = (x, y, z) -> (filter == null || filter.test(x, y, z))
				&& !ground.holdsUp(position.getBlockX(x), y, position.getBlockZ(z));
		}
		carve.call(generator, chunk, mask, randomState, materialRule, context, noiseChunk, biomes, allowed);
	}
}
