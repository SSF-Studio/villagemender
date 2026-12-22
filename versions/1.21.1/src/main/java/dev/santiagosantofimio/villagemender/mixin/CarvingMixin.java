package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.GroundKeeper;
import dev.santiagosantofimio.villagemender.VillageGround;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class CarvingMixin {
	@WrapOperation(
		method = "applyCarvers",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ProtoChunk;getOrCreateCarvingMask(Lnet/minecraft/world/level/levelgen/GenerationStep$Carving;)Lnet/minecraft/world/level/chunk/CarvingMask;")
	)
	private CarvingMask villagemender$keepRavinesOutOfVillages(
		ProtoChunk proto,
		GenerationStep.Carving step,
		Operation<CarvingMask> create,
		@Local(argsOnly = true) StructureManager structures,
		@Local(argsOnly = true) ChunkAccess chunk
	) {
		CarvingMask mask = create.call(proto, step);
		((GroundKeeper) mask).villagemender$keep(VillageGround.forCarving(structures, chunk.getPos()));
		return mask;
	}
}
