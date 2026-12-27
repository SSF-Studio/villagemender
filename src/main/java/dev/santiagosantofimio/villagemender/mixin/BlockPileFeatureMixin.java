package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.santiagosantofimio.villagemender.VillageStreets;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.feature.BlockPileFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockPileFeature.class)
public abstract class BlockPileFeatureMixin {
	@ModifyReturnValue(method = "mayPlaceOn", at = @At("RETURN"))
	private boolean villagemender$keepStreetsClear(boolean allowed, LevelAccessor level, BlockPos pos, RandomSource random) {
		return allowed && !VillageStreets.isOnStreet(level, pos);
	}
}
