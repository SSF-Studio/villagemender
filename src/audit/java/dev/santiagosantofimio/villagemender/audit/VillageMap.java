package dev.santiagosantofimio.villagemender.audit;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

final class VillageMap {
	private static final int SCALE = 4;

	private VillageMap() {
	}

	static void write(VillageSurvey.Result village, Path file) throws IOException {
		WalkGrid grid = village.grid();
		BoundingBox area = grid.area();
		BufferedImage image = new BufferedImage(area.getXSpan() * SCALE, area.getZSpan() * SCALE, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		double lowest = village.center().getY() - 16;
		for (int x = area.minX(); x <= area.maxX(); x++) {
			for (int z = area.minZ(); z <= area.maxZ(); z++) {
				List<Integer> column = grid.column(x, z);
				if (column.isEmpty()) {
					continue;
				}
				int top = column.stream().max((a, b) -> Double.compare(grid.node(a).y(), grid.node(b).y())).orElseThrow();
				float light = (float) Math.clamp((grid.node(top).y() - lowest) / 32.0, 0.0, 1.0);
				boolean connected = grid.component(top) == village.mainComponent();
				graphics.setColor(Color.getHSBColor(connected ? 0.33F : 0.0F, connected ? 0.5F : 0.0F, 0.2F + 0.65F * light));
				fill(graphics, area, x, z, 0);
			}
		}
		village.streets().forEach((street, id) -> {
			Color color = id < 0 ? new Color(120, 90, 50)
				: grid.component(id) == village.mainComponent() ? new Color(214, 178, 106)
				: new Color(255, 120, 0);
			graphics.setColor(color);
			fill(graphics, area, street.x(), street.z(), 0);
		});
		for (VillageSurvey.Entrance entrance : village.entrances()) {
			graphics.setColor(entrance.reachable() ? Color.CYAN : Color.MAGENTA);
			fill(graphics, area, entrance.position().getX(), entrance.position().getZ(), SCALE);
		}
		graphics.dispose();
		Files.createDirectories(file.getParent());
		ImageIO.write(image, "png", file.toFile());
	}

	private static void fill(Graphics2D graphics, BoundingBox area, int x, int z, int growth) {
		graphics.fillRect((x - area.minX()) * SCALE - growth, (z - area.minZ()) * SCALE - growth, SCALE + growth * 2, SCALE + growth * 2);
	}
}
