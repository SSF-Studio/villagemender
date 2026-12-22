package dev.santiagosantofimio.villagemender.audit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VillageAuditMod implements ModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("villagemender_audit");
	private static final int MAX_RING = 90;
	private static final int TICKS_BETWEEN_VILLAGES = 10;
	private static final String COLUMNS = "villages,entrances,unreachable_entrances,unreachable_entrances_behind_trees,street_columns,isolated_street_columns,obstructed_street_columns,impassable_street_steps,unsupported_floor_columns";

	private static final class Tally {
		private int villages;
		private long entrances;
		private long unreachableEntrances;
		private long entrancesBehindTrees;
		private long streetColumns;
		private long isolatedStreetColumns;
		private long obstructedStreetColumns;
		private long impassableStreetSteps;
		private long unsupportedFloorColumns;

		private void add(VillageSurvey.Result village) {
			villages++;
			entrances += village.entrances().size();
			unreachableEntrances += village.unreachableEntrances();
			entrancesBehindTrees += village.entrances().stream().filter(entrance -> !entrance.reachable() && entrance.treeInFront()).count();
			streetColumns += village.streets().size();
			isolatedStreetColumns += village.isolatedStreetColumns();
			obstructedStreetColumns += village.obstructedStreetColumns();
			impassableStreetSteps += village.impassableStreetSteps();
			unsupportedFloorColumns += village.unsupportedFloorColumns();
		}

		private String row() {
			return String.format(Locale.ROOT, "%d,%d,%d,%d,%d,%d,%d,%d,%d", villages, entrances, unreachableEntrances, entrancesBehindTrees,
				streetColumns, isolatedStreetColumns, obstructedStreetColumns, impassableStreetSteps, unsupportedFloorColumns);
		}
	}

	private record Found(VillageTheme theme, StructureStart start, int number) {
	}

	private final int wanted = Integer.getInteger("villagemender.audit.villages", 20);
	private final Set<String> only = Set.of(System.getProperty("villagemender.audit.only", "").split(","));
	private final ArrayDeque<ChunkPos> candidates = new ArrayDeque<>();
	private final ArrayDeque<Found> found = new ArrayDeque<>();
	private final Map<VillageTheme, Tally> tallies = new LinkedHashMap<>();
	private final Map<VillageTheme, Integer> queued = new LinkedHashMap<>();
	private int ring;
	private int chosen;
	private int idleTicks;
	private boolean finished;

	@Override
	public void onInitialize() {
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
	}

	private void tick(MinecraftServer server) {
		if (finished || idleTicks++ < TICKS_BETWEEN_VILLAGES) {
			return;
		}
		idleTicks = 0;
		try {
			ServerLevel level = server.overworld();
			Path report = Path.of(System.getProperty("villagemender.audit.output", "audit-results")).resolve("seed-" + level.getSeed());
			if (tallies.isEmpty()) {
				start(report);
			}
			Found village = nextVillage(level);
			if (village == null) {
				finish(server, report);
				return;
			}
			survey(level, village, report);
		} catch (Exception exception) {
			LOGGER.error("Village audit failed", exception);
			finished = true;
			server.halt(false);
		}
	}

	private void start(Path report) throws IOException {
		Files.createDirectories(report);
		Files.deleteIfExists(report.resolve("summary.csv"));
		Files.deleteIfExists(report.resolve("faults.txt"));
		Files.writeString(report.resolve("villages.csv"), "type,village,x,y,z,zombie,entrances,unreachable_entrances,street_columns,isolated_street_columns,obstructed_street_columns,impassable_street_steps,unsupported_floor_columns\n");
		Files.writeString(report.resolve("unreachable_entrances.csv"), "type,village,x,y,z,template,cause\n");
		VillageTheme.ALL.forEach(theme -> {
			tallies.put(theme, new Tally());
			queued.put(theme, 0);
		});
	}

	private Found nextVillage(ServerLevel level) {
		RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) level.registryAccess()
			.lookupOrThrow(Registries.STRUCTURE_SET)
			.getValueOrThrow(BuiltinStructureSets.VILLAGES)
			.placement();
		while (found.isEmpty()) {
			if (!only.contains("") && chosen == only.size()) {
				return null;
			}
			if (queued.values().stream().allMatch(count -> count >= wanted)) {
				return null;
			}
			if (candidates.isEmpty()) {
				if (ring > MAX_RING) {
					return null;
				}
				addRing(level.getSeed(), placement);
				continue;
			}
			ChunkPos candidate = candidates.poll();
			ChunkAccess chunk = level.getChunk(candidate.x(), candidate.z(), ChunkStatus.STRUCTURE_STARTS, true);
			for (VillageTheme theme : VillageTheme.ALL) {
				Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(theme.structure());
				StructureStart start = chunk.getStartForStructure(structure);
				if (start != null && start.isValid() && queued.get(theme) < wanted) {
					int number = queued.merge(theme, 1, Integer::sum);
					if (only.contains("") || only.contains(typeName(theme) + "-" + number)) {
						found.add(new Found(theme, start, number));
						chosen++;
					}
				}
			}
		}
		return found.poll();
	}

	private void addRing(long seed, RandomSpreadStructurePlacement placement) {
		for (int regionX = -ring; regionX <= ring; regionX++) {
			for (int regionZ = -ring; regionZ <= ring; regionZ++) {
				if (Math.max(Math.abs(regionX), Math.abs(regionZ)) == ring) {
					candidates.add(placement.getPotentialStructureChunk(seed, regionX * placement.spacing(), regionZ * placement.spacing()));
				}
			}
		}
		ring++;
	}

	private void survey(ServerLevel level, Found found, Path report) throws IOException {
		VillageSurvey.Result village = VillageSurvey.of(level, found.start(), found.theme());
		String type = typeName(found.theme());
		Tally tally = tallies.get(found.theme());
		tally.add(village);
		String row = String.format(Locale.ROOT, "%s,%d,%d,%d,%d,%b,%d,%d,%d,%d,%d,%d,%d%n",
			type, found.number(), village.center().getX(), village.center().getY(), village.center().getZ(), village.zombie(),
			village.entrances().size(), village.unreachableEntrances(), village.streets().size(),
			village.isolatedStreetColumns(), village.obstructedStreetColumns(), village.impassableStreetSteps(), village.unsupportedFloorColumns());
		append(report.resolve("villages.csv"), row);
		village.entrances().stream().filter(entrance -> !entrance.reachable()).forEach(entrance -> append(
			report.resolve("unreachable_entrances.csv"),
			String.format(Locale.ROOT, "%s,%d,%d,%d,%d,%s,%s%n", type, found.number(), entrance.position().getX(), entrance.position().getY(), entrance.position().getZ(), entrance.template(), entrance.treeInFront() ? "tree" : "terrain")));
		VillageFaults.write(level, village, type + "-" + found.number(), report.resolve("faults.txt"));
		VillageMap.write(village, Path.of("maps", type + "-" + found.number() + ".png"));
		VillageView.write(level, village.center(), Path.of("maps", type + "-" + found.number() + "-view.png"));
		writeSummary(report);
		LOGGER.info("Village {}", row.strip());
	}

	private void writeSummary(Path report) throws IOException {
		StringBuilder summary = new StringBuilder("type," + COLUMNS + "\n");
		tallies.forEach((theme, tally) -> summary.append(typeName(theme)).append(',').append(tally.row()).append('\n'));
		Files.writeString(report.resolve("summary.csv"), summary.toString());
	}

	private void finish(MinecraftServer server, Path report) throws IOException {
		writeSummary(report);
		LOGGER.info("Village audit finished: {}", report.toAbsolutePath());
		finished = true;
		server.halt(false);
	}

	private static String typeName(VillageTheme theme) {
		return theme.structure().identifier().getPath().replace("village_", "");
	}

	private static void append(Path file, String line) {
		try {
			Files.writeString(file, line, StandardOpenOption.APPEND);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
