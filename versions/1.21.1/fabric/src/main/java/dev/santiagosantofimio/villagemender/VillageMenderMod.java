package dev.santiagosantofimio.villagemender;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class VillageMenderMod implements ModInitializer {
	public static final String MOD_ID = "villagemender";
	private static final ResourceLocation VILLAGE_REPAIR = ResourceLocation.fromNamespaceAndPath(MOD_ID, "village_repair");

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.FEATURE, VILLAGE_REPAIR, VillageRepairFeature.INSTANCE);
		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld(),
			GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
			ResourceKey.create(Registries.PLACED_FEATURE, VILLAGE_REPAIR)
		);
	}
}
