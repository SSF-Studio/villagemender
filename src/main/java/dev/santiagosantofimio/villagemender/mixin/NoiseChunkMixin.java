package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageGround;
import dev.santiagosantofimio.villagemender.VillageNoise;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin implements VillageNoise {
	@Unique
	private VillageGround villagemender$shapedGround;

	@Override
	public VillageGround villagemender$shapedGround() {
		return villagemender$shapedGround;
	}

	@Override
	public void villagemender$rememberShapedGround(VillageGround ground) {
		villagemender$shapedGround = ground;
	}
}
