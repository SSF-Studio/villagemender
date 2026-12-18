package dev.santiagosantofimio.villagemender.audit;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

final class VillageView {
	private static final int RADIUS = 60;
	private static final int DOWN = 22;
	private static final int UP = 30;

	private VillageView() {
	}

	static void write(ServerLevel level, BlockPos center, Path file) throws IOException {
		BoundingBox area = new BoundingBox(
			center.getX() - RADIUS, center.getY() - DOWN, center.getZ() - RADIUS,
			center.getX() + RADIUS, center.getY() + UP, center.getZ() + RADIUS
		);
		int size = RADIUS * 2 + 1;
		BufferedImage image = new BufferedImage(size * 8, size * 4 + (DOWN + UP) * 4 + 8, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setColor(new Color(150, 190, 230));
		graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int depth = 0; depth <= (size - 1) * 2; depth++) {
			for (int x = Math.max(0, depth - size + 1); x <= Math.min(depth, size - 1); x++) {
				int z = depth - x;
				for (int y = area.minY(); y <= area.maxY(); y++) {
					BlockState state = level.getBlockState(pos.set(area.minX() + x, y, area.minZ() + z));
					int color = state.isAir() ? 0 : state.getMapColor(level, pos).col;
					if (color == 0) {
						continue;
					}
					int left = (x - z + size - 1) * 4;
					int top = depth * 2 + (area.maxY() - y) * 4;
					graphics.setColor(shade(color, 1.0F));
					graphics.fillRect(left, top, 8, 4);
					graphics.setColor(shade(color, 0.75F));
					graphics.fillRect(left, top + 4, 4, 4);
					graphics.setColor(shade(color, 0.55F));
					graphics.fillRect(left + 4, top + 4, 4, 4);
				}
			}
		}
		graphics.dispose();
		Files.createDirectories(file.getParent());
		ImageIO.write(image, "png", file.toFile());
	}

	private static Color shade(int color, float light) {
		return new Color((int) ((color >> 16 & 255) * light), (int) ((color >> 8 & 255) * light), (int) ((color & 255) * light));
	}
}
