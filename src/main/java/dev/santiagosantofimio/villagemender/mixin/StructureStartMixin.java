package dev.santiagosantofimio.villagemender.mixin;

import dev.santiagosantofimio.villagemender.VillageShape;
import dev.santiagosantofimio.villagemender.VillageShaped;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(StructureStart.class)
public abstract class StructureStartMixin implements VillageShaped {
	@Unique
	private volatile VillageShape villagemender$shape;

	@Override
	public VillageShape villagemender$shape() {
		return villagemender$shape;
	}

	@Override
	public void villagemender$rememberShape(VillageShape shape) {
		villagemender$shape = shape;
	}
}
