package dev.santiagosantofimio.villagemender;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class VillageRepairFeature extends Feature<NoneFeatureConfiguration> {
	public static final VillageRepairFeature INSTANCE = new VillageRepairFeature();

	private VillageRepairFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		return VillageRepair.run(context.level());
	}
}
