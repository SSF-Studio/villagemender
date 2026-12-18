package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.GroundKeeper;
import dev.santiagosantofimio.villagemender.VillageGround;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(NoiseChunk.class)
public abstract class GroundKeeperMixin implements GroundKeeper {
	@Unique
	private VillageGround villagemender$ground;

	@Override
	public VillageGround villagemender$ground() {
		return villagemender$ground;
	}

	@Override
	public void villagemender$keep(VillageGround ground) {
		villagemender$ground = ground;
	}
}
