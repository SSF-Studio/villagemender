package dev.santiagosantofimio.villagemender;

import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

final class ConfigFolder {
	private ConfigFolder() {
	}

	static Path path() {
		return FMLPaths.CONFIGDIR.get();
	}
}
