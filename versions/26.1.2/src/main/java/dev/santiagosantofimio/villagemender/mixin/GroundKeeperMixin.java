package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.santiagosantofimio.villagemender.GroundKeeper;
import dev.santiagosantofimio.villagemender.VillageGround;
import net.minecraft.world.level.chunk.CarvingMask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CarvingMask.class)
public abstract class GroundKeeperMixin implements GroundKeeper {
	@Unique
	private VillageGround villagemender$ground;

	@ModifyReturnValue(method = "get", at = @At("RETURN"))
	private boolean villagemender$treatVillageGroundAsCarved(boolean carved, int x, int y, int z) {
		return carved || villagemender$ground != null
			&& villagemender$ground.holdsUp(villagemender$ground.bounds().minX() + (x & 15), y, villagemender$ground.bounds().minZ() + (z & 15));
	}

	@Override
	public VillageGround villagemender$ground() {
		return villagemender$ground;
	}

	@Override
	public void villagemender$keep(VillageGround ground) {
		villagemender$ground = ground;
	}
}
