package dev.santiagosantofimio.villagemender;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

final class ConfigFolder {
	private ConfigFolder() {
	}

	static Path path() {
		return FabricLoader.getInstance().getConfigDir();
	}
}
