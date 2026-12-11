package dev.santiagosantofimio.villagemender;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

public record VillageTheme(
	ResourceKey<Structure> structure,
	Set<String> pathBlocks,
	Block road,
	Block fill,
	Block stairs,
	Block deckSlab,
	Block foundation
) {
	public static final VillageTheme PLAINS = new VillageTheme(
		BuiltinStructures.VILLAGE_PLAINS, Set.of("minecraft:dirt_path"),
		Blocks.DIRT_PATH, Blocks.ROOTED_DIRT, Blocks.COBBLESTONE_STAIRS, Blocks.OAK_SLAB, Blocks.COBBLESTONE
	);
	public static final VillageTheme DESERT = new VillageTheme(
		BuiltinStructures.VILLAGE_DESERT, Set.of("minecraft:smooth_sandstone", "minecraft:terracotta"),
		Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.SANDSTONE
	);
	public static final VillageTheme SAVANNA = new VillageTheme(
		BuiltinStructures.VILLAGE_SAVANNA, Set.of("minecraft:dirt_path"),
		Blocks.DIRT_PATH, Blocks.ROOTED_DIRT, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.COBBLESTONE
	);
	public static final VillageTheme SNOWY = new VillageTheme(
		BuiltinStructures.VILLAGE_SNOWY, Set.of("minecraft:dirt_path"),
		Blocks.DIRT_PATH, Blocks.ROOTED_DIRT, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.COBBLESTONE
	);
	public static final VillageTheme TAIGA = new VillageTheme(
		BuiltinStructures.VILLAGE_TAIGA, Set.of("minecraft:dirt_path"),
		Blocks.DIRT_PATH, Blocks.ROOTED_DIRT, Blocks.COBBLESTONE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.COBBLESTONE
	);
	public static final List<VillageTheme> ALL = List.of(PLAINS, DESERT, SAVANNA, SNOWY, TAIGA);

	BlockState deck() {
		return deckSlab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
	}

	static boolean isDeck(BlockState state) {
		return state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE
			&& ALL.stream().anyMatch(theme -> state.is(theme.deckSlab));
	}

	static boolean isFill(BlockState state) {
		return state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.CUT_SANDSTONE);
	}
}
