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
import net.minecraft.nbt.Tag;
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
		List<BlockState> palette = saved.getList("palette", Tag.TAG_COMPOUND).stream()
			.map(state -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) state))
			.toList();
		Map<BlockPos, String> solid = new LinkedHashMap<>();
		List<Door> doors = new ArrayList<>();
		saved.getList("blocks", Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).forEach(block -> {
			ListTag coordinates = block.getList("pos", Tag.TAG_INT);
			BlockPos position = new BlockPos(coordinates.getInt(0), coordinates.getInt(1), coordinates.getInt(2));
			BlockState state = palette.get(block.getInt("state"));
			String result = state.is(Blocks.JIGSAW)
				? block.getCompound("nbt").getString("final_state").split("\\[")[0]
				: BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
			if (!result.isEmpty() && !result.equals("minecraft:air") && !result.equals("minecraft:structure_void")) {
				solid.put(position, result);
			}
			if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
				doors.add(new Door(position, state.getValue(DoorBlock.FACING)));
			}
		});
		return new TemplateContents(solid, doors);
	}
}
