package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.santiagosantofimio.villagemender.Villages;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Structure.class)
public abstract class StructureMixin {
	@Inject(method = "generate", at = @At("HEAD"))
	private void villagemender$noticeVillage(CallbackInfoReturnable<StructureStart> result, @Local(argsOnly = true) RegistryAccess registries) {
		Villages.beginGenerating((Structure) (Object) this, registries);
	}

	@Inject(method = "generate", at = @At("RETURN"))
	private void villagemender$forgetVillage(CallbackInfoReturnable<StructureStart> result) {
		Villages.endGenerating(result.getReturnValue());
	}
}
