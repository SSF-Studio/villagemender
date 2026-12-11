package dev.santiagosantofimio.villagemender;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

record TemplateContents(Map<BlockPos, String> solid, List<Door> doors) {
	private static final Map<StructureTemplate, TemplateContents> CACHE = new ConcurrentHashMap<>();

	record Door(BlockPos position, Direction facing) {
	}

	List<BlockPos> blocksIn(Set<String> names) {
		return solid.entrySet().stream().filter(entry -> names.contains(entry.getValue())).map(Map.Entry::getKey).toList();
	}

	static TemplateContents of(StructureTemplate template) {
		return CACHE.computeIfAbsent(template, TemplateContents::read);
	}

	private static TemplateContents read(StructureTemplate template) {
		CompoundTag saved = template.save(new CompoundTag());
		List<BlockState> palette = saved.getListOrEmpty("palette").compoundStream()
			.map(state -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK, state))
			.toList();
		Map<BlockPos, String> solid = new LinkedHashMap<>();
		List<Door> doors = new ArrayList<>();
		saved.getListOrEmpty("blocks").compoundStream().forEach(block -> {
			ListTag coordinates = block.getListOrEmpty("pos");
			BlockPos position = new BlockPos(coordinates.getIntOr(0, 0), coordinates.getIntOr(1, 0), coordinates.getIntOr(2, 0));
			BlockState state = palette.get(block.getIntOr("state", 0));
			String result = state.is(Blocks.JIGSAW)
				? block.getCompoundOrEmpty("nbt").getStringOr("final_state", "minecraft:air").split("\\[")[0]
				: BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
			if (!result.equals("minecraft:air") && !result.equals("minecraft:structure_void")) {
				solid.put(position, result);
			}
			if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
				doors.add(new Door(position, state.getValue(DoorBlock.FACING)));
			}
		});
		return new TemplateContents(solid, doors);
	}
}
