package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.santiagosantofimio.villagemender.VillageCellars;
import net.minecraft.world.level.levelgen.structure.pools.LegacySinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LegacySinglePoolElement.class)
public abstract class LegacySinglePoolElementMixin {
	@ModifyReturnValue(method = "getSettings", at = @At("RETURN"))
	private StructurePlaceSettings villagemender$digOutCellar(StructurePlaceSettings settings) {
		return VillageCellars.digOut(settings);
	}
}
