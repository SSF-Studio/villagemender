package dev.santiagosantofimio.villagemender;

import net.minecraft.world.level.levelgen.Beardifier;

public interface GroundShaped {
	Beardifier villagemender$withGround(VillageGround ground);

	void villagemender$setGround(VillageGround ground);
}
