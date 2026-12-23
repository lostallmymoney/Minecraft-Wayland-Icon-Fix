package io.github.lostallmymoney.waylandiconfix;

import static io.github.lostallmymoney.waylandiconfix.WaylandIconFix.LOGGER;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Maintains one desktop entry per icon in {@code ~/.local/share/applications/wayland-icon-fix/}, and copies the
 * selected icon's entry into place as {@code applications/Minecraft.desktop}.
 *
 * <p>Every entry's StartupWMClass is "Minecraft", matching the game window's WM_CLASS instance name (X11) or
 * app_id (Wayland), so GNOME matches the window to the entry in place and shows its icon.
 */
public final class DesktopEntries {
	private static final Pattern SVG_ROOT_TAG = Pattern.compile("<svg\\b[^>]*>");
	private static final Pattern VIEW_BOX = Pattern.compile("\\sviewBox=\"([^\"]*)\"");

	private DesktopEntries() {
	}

	/**
	 * The app id is always "Minecraft": it becomes the window's Wayland app_id and X11 WM_CLASS instance name,
	 * while SDL derives the WM_CLASS class name "Minecraft-<version>" from the app metadata, so tools matching
	 * Minecraft by its window class keep working.
	 */
	public static final String APP_ID = "Minecraft";

	/**
	 * Keeps one desktop entry and squared SVG per icon in the mod's folder, and copies the selected icon's entry
	 * into place as {@code applications/Minecraft.desktop}, where GNOME matches it to the game window. Files are
	 * only rewritten when their content changes. Does nothing outside Linux.
	 */
	public static void sync(List<String> icons) {
		if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("linux")) {
			return;
		}
		Path folder = folder();
		Set<String> wantedFiles = new HashSet<>();
		try {
			Files.createDirectories(folder);
			String selected = IconFolder.selected();
			for (String icon : icons) {
				String entryName = icon.substring(0, icon.lastIndexOf('.')) + ".desktop";
				Path squaredIcon = folder.resolve(icon);
				try {
					writeIfChanged(squaredIcon, squareViewBox(Files.readString(IconFolder.path(icon))));
					String entry = desktopEntry(squaredIcon);
					writeIfChanged(folder.resolve(entryName), entry);
					if (icon.equals(selected)) {
						// Copy the selected icon's entry into place, directly under applications/, so its
						// desktop file id is exactly the window's app id.
						writeIfChanged(folder.getParent().resolve(APP_ID + ".desktop"), entry);
					}
					wantedFiles.add(icon);
					wantedFiles.add(entryName);
				} catch (IOException e) {
					LOGGER.error("Failed to write the desktop entry for {}", icon, e);
				}
			}
			try (Stream<Path> files = Files.list(folder)) {
				for (Path file : files.filter(file -> !wantedFiles.contains(file.getFileName().toString())).toList()) {
					Files.deleteIfExists(file);
				}
			}
		} catch (IOException e) {
			LOGGER.error("Failed to update the desktop entries in {}", folder, e);
		}
	}

	/** {@code $XDG_DATA_HOME/applications/wayland-icon-fix}, where XDG_DATA_HOME defaults to {@code ~/.local/share}. */
	private static Path folder() {
		String dataHome = System.getenv("XDG_DATA_HOME");
		// The XDG spec says a relative XDG_DATA_HOME must be ignored.
		Path base = dataHome == null || dataHome.isBlank() || !Path.of(dataHome).isAbsolute()
				? Path.of(System.getProperty("user.home"), ".local", "share")
				: Path.of(dataHome);
		return base.resolve("applications").resolve(WaylandIconFix.MOD_ID);
	}

	/** NoDisplay keeps these entries out of the app grid: they only exist to be matched with the game window. */
	private static String desktopEntry(Path icon) {
		return """
			[Desktop Entry]
			Type=Application
			Name=Minecraft
			Comment=Minecraft window icon, managed by the Wayland Icon Fix mod
			Icon=%s
			Exec=%s
			Terminal=false
			NoDisplay=true
			StartupWMClass=%s
			Categories=Game;
			""".formatted(escapeValue(icon.toAbsolutePath().toString()), exec(), APP_ID);
	}

	/**
	 * Relaunches the game if an entry is opened, e.g. from a pinned dock icon. The launcher is derived from the
	 * environment instead of assuming one setup: Prism Launcher passes the instance id in INST_ID, other launchers
	 * are used when they are installed, and with none of them the entry simply does nothing when opened.
	 */
	private static String exec() {
		String instanceId = System.getenv("INST_ID");
		if (instanceId != null && !instanceId.isBlank()) {
			return "prismlauncher --launch " + quoteExecArgument(instanceId);
		}
		for (String launcher : List.of("prismlauncher", "minecraft-launcher", "multimc", "atlauncher", "gdlauncher")) {
			if (onPath(launcher)) {
				return launcher;
			}
		}
		return "true";
	}

	private static boolean onPath(String program) {
		String path = System.getenv("PATH");
		if (path == null) {
			return false;
		}
		for (String directory : path.split(":")) {
			if (!directory.isBlank() && Files.isExecutable(Path.of(directory, program))) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Pads the root viewBox to a square around the artwork, because the dock stretches non-square icons.
	 * SVGs without a four-number viewBox are returned unchanged.
	 */
	private static String squareViewBox(String svg) {
		Matcher rootTag = SVG_ROOT_TAG.matcher(svg);
		if (!rootTag.find()) {
			return svg;
		}
		Matcher viewBox = VIEW_BOX.matcher(rootTag.group());
		if (!viewBox.find()) {
			return svg;
		}
		String[] numbers = viewBox.group(1).trim().split("[\\s,]+");
		if (numbers.length != 4) {
			return svg;
		}
		float x;
		float y;
		float width;
		float height;
		try {
			x = Float.parseFloat(numbers[0]);
			y = Float.parseFloat(numbers[1]);
			width = Float.parseFloat(numbers[2]);
			height = Float.parseFloat(numbers[3]);
		} catch (NumberFormatException e) {
			return svg;
		}
		float side = Math.max(width, height);
		String squareAttributes = " width=\"512\" height=\"512\" viewBox=\"%s %s %s %s\"".formatted(x - (side - width) / 2, y - (side - height) / 2, side, side);
		String otherAttributes = rootTag.group().substring("<svg".length()).replaceAll("\\s(width|height|viewBox|preserveAspectRatio)=\"[^\"]*\"", "");
		return svg.substring(0, rootTag.start()) + "<svg" + squareAttributes + otherAttributes + svg.substring(rootTag.end());
	}

	private static void writeIfChanged(Path file, String content) throws IOException {
		if (Files.isRegularFile(file) && Files.readString(file).equals(content)) {
			return;
		}
		// Write to a temporary file and rename it, so GNOME never reads a half-written file.
		Path temporary = file.resolveSibling("." + file.getFileName() + ".tmp");
		Files.writeString(temporary, content);
		Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}

	/** Quotes an Exec argument as described by the Desktop Entry Specification. */
	private static String quoteExecArgument(String argument) {
		String quoted = "\"" + argument.replace("\\", "\\\\").replace("\"", "\\\"").replace("`", "\\`").replace("$", "\\$") + "\"";
		return escapeValue(quoted).replace("%", "%%");
	}

	/** Escapes a string value as described by the Desktop Entry Specification. */
	private static String escapeValue(String value) {
		return value.replace("\\", "\\\\").replace("\n", "\\n");
	}
}
