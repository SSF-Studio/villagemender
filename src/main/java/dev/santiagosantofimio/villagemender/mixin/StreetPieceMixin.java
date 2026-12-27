package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.VillageCellars;
import dev.santiagosantofimio.villagemender.VillageStreets;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PoolElementStructurePiece.class)
public abstract class StreetPieceMixin {
	@Inject(
		method = "place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/core/BlockPos;Z)V",
		at = @At("HEAD")
	)
	private void villagemender$prepareCellar(CallbackInfo info) {
		VillageCellars.beginPlacing((PoolElementStructurePiece) (Object) this);
	}

	@Inject(
		method = "place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/core/BlockPos;Z)V",
		at = @At("TAIL")
	)
	private void villagemender$clearHeadroom(
		CallbackInfo info,
		@Local(argsOnly = true) WorldGenLevel level,
		@Local(argsOnly = true) BoundingBox area
	) {
		VillageCellars.endPlacing();
		VillageStreets.clearHeadroom(level, (PoolElementStructurePiece) (Object) this, area);
	}
}
