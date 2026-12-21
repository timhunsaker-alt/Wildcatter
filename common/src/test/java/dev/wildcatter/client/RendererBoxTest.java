package dev.wildcatter.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * NeoForge draws a block entity only while its renderer's bounding box is in view, and takes one block unless the renderer gives a box; the other
 * loader has no such check. So every renderer that says it draws off its own block's place must give one, or on NeoForge what it draws vanishes
 * as soon as its block leaves the screen.
 */
class RendererBoxTest {
	@Test
	void whatDrawsPastItsBlockGivesNeoForgeABox() throws Exception {
		Path dir = Path.of(CoolingTowerRenderer.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolve("dev/wildcatter/client");
		List<String> missing = new ArrayList<>();
		int reaching = 0;
		try (Stream<Path> files = Files.list(dir)) {
			for (Path file : files.filter(f -> f.getFileName().toString().endsWith("Renderer.class")).toList()) {
				String name = file.getFileName().toString().replace(".class", "");
				List<String> methods = Stream.of(Class.forName("dev.wildcatter.client." + name, false, getClass().getClassLoader()).getDeclaredMethods())
						.map(Method::getName).toList();
				if (methods.contains("shouldRenderOffScreen")) {
					reaching++;
					if (!methods.contains("getRenderBoundingBox")) {
						missing.add(name);
					}
				}
			}
		}
		assertTrue(reaching >= 8, "the renderers that reach past their block should be found: " + reaching);
		assertEquals(List.of(), missing);
	}
}
