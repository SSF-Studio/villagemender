package dev.santiagosantofimio.villagemender.audit;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

record VillageTheme(ResourceKey<Structure> structure, Set<String> pathBlocks, Block road) {
	static final VillageTheme PLAINS = new VillageTheme(BuiltinStructures.VILLAGE_PLAINS, Set.of("minecraft:dirt_path"), Blocks.DIRT_PATH);
	static final VillageTheme DESERT = new VillageTheme(BuiltinStructures.VILLAGE_DESERT, Set.of("minecraft:smooth_sandstone", "minecraft:terracotta"), Blocks.SMOOTH_SANDSTONE);
	static final VillageTheme SAVANNA = new VillageTheme(BuiltinStructures.VILLAGE_SAVANNA, Set.of("minecraft:dirt_path"), Blocks.DIRT_PATH);
	static final VillageTheme SNOWY = new VillageTheme(BuiltinStructures.VILLAGE_SNOWY, Set.of("minecraft:dirt_path"), Blocks.DIRT_PATH);
	static final VillageTheme TAIGA = new VillageTheme(BuiltinStructures.VILLAGE_TAIGA, Set.of("minecraft:dirt_path"), Blocks.DIRT_PATH);
	static final List<VillageTheme> ALL = List.of(PLAINS, DESERT, SAVANNA, SNOWY, TAIGA);
}
