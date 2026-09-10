package io.github.lostallmymoney.waylandiconfix;

import static io.github.lostallmymoney.waylandiconfix.WaylandIconFix.LOGGER;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/**
 * The icon folder, {@code config/wayland-icon-fix/}, holding the bundled icons and any SVG the player adds.
 * The selected icon is saved in {@code config/wayland-icon-fix.properties}.
 */
public final class IconFolder {
	private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve(WaylandIconFix.MOD_ID);
	private static final Path SELECTION_FILE = FabricLoader.getInstance().getConfigDir().resolve(WaylandIconFix.MOD_ID + ".properties");
	private static final List<String> BUNDLED_ICONS = List.of("Minecraft_2013.svg", "Minecraft_2016.svg", "Minecraft_2021.svg");
	private static final String DEFAULT_ICON = "Minecraft_2021.svg";

	private IconFolder() {
	}

	/** Copies the bundled icons into the folder, restoring any that were deleted or modified. */
	public static void installBundledIcons() {
		try {
			Files.createDirectories(FOLDER);
		} catch (IOException e) {
			LOGGER.error("Failed to create {}", FOLDER, e);
			return;
		}
		for (String icon : BUNDLED_ICONS) {
			String resource = "/assets/" + WaylandIconFix.MOD_ID + "/icons/" + icon;
			try (InputStream in = IconFolder.class.getResourceAsStream(resource)) {
				if (in == null) {
					throw new IOException("Missing resource " + resource);
				}
				byte[] bundled = in.readAllBytes();
				Path target = path(icon);
				if (!Files.isRegularFile(target) || !Arrays.equals(Files.readAllBytes(target), bundled)) {
					Files.write(target, bundled);
				}
			} catch (IOException e) {
				LOGGER.error("Failed to install the bundled icon {}", icon, e);
			}
		}
	}

	/** File names of the SVGs in the folder, sorted. */
	public static List<String> list() {
		try (Stream<Path> files = Files.list(FOLDER)) {
			return files.filter(Files::isRegularFile)
				.map(file -> file.getFileName().toString())
				.filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".svg"))
				.sorted()
				.toList();
		} catch (IOException e) {
			LOGGER.error("Failed to list {}", FOLDER, e);
			return List.of();
		}
	}

	public static Path path(String icon) {
		return FOLDER.resolve(icon);
	}

	/** The saved icon if it still exists, otherwise the default icon, otherwise the first one; null if there are none. */
	public static @Nullable String selected() {
		List<String> icons = list();
		String saved = readSelection();
		if (saved != null && icons.contains(saved)) {
			return saved;
		}
		if (icons.contains(DEFAULT_ICON)) {
			return DEFAULT_ICON;
		}
		return icons.isEmpty() ? null : icons.getFirst();
	}

	/** Selects and saves the icon after the current one; null if there are none. */
	public static @Nullable String selectNext() {
		List<String> icons = list();
		if (icons.isEmpty()) {
			return null;
		}
		String next = icons.get((icons.indexOf(selected()) + 1) % icons.size());
		writeSelection(next);
		return next;
	}

	private static @Nullable String readSelection() {
		if (!Files.isRegularFile(SELECTION_FILE)) {
			return null;
		}
		Properties properties = new Properties();
		try (InputStream in = Files.newInputStream(SELECTION_FILE)) {
			properties.load(in);
		} catch (IOException e) {
			LOGGER.error("Failed to read {}", SELECTION_FILE, e);
			return null;
		}
		return properties.getProperty("selected");
	}

	private static void writeSelection(String icon) {
		Properties properties = new Properties();
		properties.setProperty("selected", icon);
		try (OutputStream out = Files.newOutputStream(SELECTION_FILE)) {
			properties.store(out, "Wayland Icon Fix: selected icon");
		} catch (IOException e) {
			LOGGER.error("Failed to write {}", SELECTION_FILE, e);
		}
	}
}
