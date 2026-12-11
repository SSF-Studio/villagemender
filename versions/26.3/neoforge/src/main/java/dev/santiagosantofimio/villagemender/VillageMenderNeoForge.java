package dev.santiagosantofimio.villagemender;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("villagemender")
public final class VillageMenderNeoForge {
	public VillageMenderNeoForge(IEventBus modBus) {
		DeferredRegister<MapCodec<? extends Feature>> features = DeferredRegister.create(Registries.FEATURE_TYPE, "villagemender");
		features.register("village_repair", () -> VillageRepairFeature.CODEC);
		features.register(modBus);
	}
}
