package dev.santiagosantofimio.villagemender;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record Settings(
	boolean gentleLayout,
	int maxEarthwork,
	boolean shapeGround,
	boolean blockCavesUnderVillages,
	boolean keepTreesOffHouses,
	boolean moddedVillages
) {
	private static final Logger LOGGER = LoggerFactory.getLogger("villagemender");
	private static final String FILE = "villagemender.properties";
	private static final int LEAST_EARTHWORK = 3;
	private static final int MOST_EARTHWORK = 24;
	private static final Settings DEFAULTS = new Settings(true, 10, true, true, true, true);

	private static final class Loaded {
		private static final Settings SETTINGS = load(ConfigFolder.path().resolve(FILE));
	}

	public static Settings get() {
		return Loaded.SETTINGS;
	}

	static Settings load(Path file) {
		Properties saved = new Properties();
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				saved.load(reader);
			} catch (IOException | IllegalArgumentException exception) {
				LOGGER.warn("Could not read {}, using the default settings", file, exception);
				return DEFAULTS;
			}
		}
		Settings settings = new Settings(
			flag(saved, "gentle_layout", DEFAULTS.gentleLayout),
			earthwork(saved),
			flag(saved, "shape_ground", DEFAULTS.shapeGround),
			flag(saved, "block_caves_under_villages", DEFAULTS.blockCavesUnderVillages),
			flag(saved, "keep_trees_off_houses", DEFAULTS.keepTreesOffHouses),
			flag(saved, "modded_villages", DEFAULTS.moddedVillages)
		);
		if (saved.size() < settings.lines().size()) {
			settings.save(file);
		}
		return settings;
	}

	private List<String> lines() {
		return List.of(
			"gentle_layout=" + gentleLayout,
			"max_earthwork=" + maxEarthwork,
			"shape_ground=" + shapeGround,
			"block_caves_under_villages=" + blockCavesUnderVillages,
			"keep_trees_off_houses=" + keepTreesOffHouses,
			"modded_villages=" + moddedVillages
		);
	}

	private void save(Path file) {
		try {
			Files.createDirectories(file.getParent());
			Files.write(file, lines());
		} catch (IOException exception) {
			LOGGER.warn("Could not write {}", file, exception);
		}
	}

	private static boolean flag(Properties saved, String name, boolean otherwise) {
		String value = saved.getProperty(name, String.valueOf(otherwise)).strip();
		if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
			return Boolean.parseBoolean(value);
		}
		LOGGER.warn("{} must be true or false, not {}. Using {}", name, value, otherwise);
		return otherwise;
	}

	private static int earthwork(Properties saved) {
		String value = saved.getProperty("max_earthwork", String.valueOf(DEFAULTS.maxEarthwork)).strip();
		try {
			return Math.clamp(Integer.parseInt(value), LEAST_EARTHWORK, MOST_EARTHWORK);
		} catch (NumberFormatException exception) {
			LOGGER.warn("max_earthwork must be a whole number, not {}. Using {}", value, DEFAULTS.maxEarthwork);
			return DEFAULTS.maxEarthwork;
		}
	}
}
