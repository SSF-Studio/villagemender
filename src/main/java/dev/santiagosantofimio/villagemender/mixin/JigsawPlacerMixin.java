package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.VillageSite;
import java.util.List;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class JigsawPlacerMixin {
	@Shadow
	@Final
	private ChunkGenerator chunkGenerator;
	@Shadow
	@Final
	private List<?> pieces;
	@Unique
	private VillageSite villagemender$site;
	@Unique
	private int villagemender$doorstep;

	@WrapOperation(
		method = "tryPlacingChildren",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;getFirstFreeHeight(IILnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/RandomState;)I")
	)
	private int villagemender$buildOnEvenGround(
		ChunkGenerator generator,
		int x,
		int z,
		Heightmap.Types type,
		LevelHeightAccessor heights,
		RandomState randomState,
		Operation<Integer> terrain
	) {
		VillageSite site = villagemender$siteFor(heights, randomState);
		if (site == null) {
			return terrain.call(generator, x, z, type, heights, randomState);
		}
		villagemender$doorstep = site.ground(x, z);
		return villagemender$doorstep;
	}

	@WrapOperation(
		method = "tryPlacingChildren",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z")
	)
	private boolean villagemender$skipCliffsAndCrowdedTrees(
		VoxelShape free,
		VoxelShape candidate,
		BooleanOp operation,
		Operation<Boolean> blocked,
		@Local(argsOnly = true) PoolElementStructurePiece source,
		@Local(argsOnly = true) LevelHeightAccessor heights,
		@Local(argsOnly = true) RandomState randomState,
		@Local(ordinal = 1) StructurePoolElement element,
		@Local(ordinal = 3) BoundingBox box
	) {
		if (blocked.call(free, candidate, operation)) {
			return true;
		}
		VillageSite site = villagemender$siteFor(heights, randomState);
		return site != null && !site.accepts(pieces, source, element, box, villagemender$doorstep);
	}

	@Unique
	private VillageSite villagemender$siteFor(LevelHeightAccessor heights, RandomState randomState) {
		if (villagemender$site == null) {
			villagemender$site = VillageSite.of(chunkGenerator, heights, randomState, pieces);
		}
		return villagemender$site;
	}
}
