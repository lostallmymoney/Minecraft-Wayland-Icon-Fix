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
import org.jspecify.annotations.Nullable;

/**
 * Maintains one desktop entry per icon in {@code ~/.local/share/applications/wayland-icon-fix/}.
 *
 * <p>Each icon has an app id, which is both its entry's StartupWMClass and the WM_CLASS instance name (X11) or
 * app_id (Wayland) the game window gets when that icon is selected. GNOME matches the window to the entry and shows
 * the entry's icon.
 */
public final class DesktopEntries {
	private static final Pattern SVG_ROOT_TAG = Pattern.compile("<svg\\b[^>]*>");
	private static final Pattern VIEW_BOX = Pattern.compile("\\sviewBox=\"([^\"]*)\"");

	private DesktopEntries() {
	}

	/** The app id of an icon file, e.g. "Minecraft_2013.svg" -> "wayland-icon-fix.Minecraft_2013". */
	public static String appId(@Nullable String icon) {
		if (icon == null) {
			return WaylandIconFix.MOD_ID;
		}
		String name = icon.substring(0, icon.lastIndexOf('.'));
		return WaylandIconFix.MOD_ID + "." + name.replaceAll("[^A-Za-z0-9_-]", "_");
	}

	/**
	 * Writes a desktop entry and a squared copy of the SVG for each icon, and deletes the files of icons that no
	 * longer exist. Files are only rewritten when their content changes. Does nothing outside Linux.
	 */
	public static void sync(List<String> icons) {
		if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("linux")) {
			return;
		}
		Path folder = folder();
		Set<String> wantedFiles = new HashSet<>();
		try {
			Files.createDirectories(folder);
			for (String icon : icons) {
				String appId = appId(icon);
				Path squaredIcon = folder.resolve(appId + ".svg");
				try {
					writeIfChanged(squaredIcon, squareViewBox(Files.readString(IconFolder.path(icon))));
					writeIfChanged(folder.resolve(appId + ".desktop"), desktopEntry(appId, squaredIcon));
					wantedFiles.add(appId + ".svg");
					wantedFiles.add(appId + ".desktop");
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
		Path base = dataHome == null || dataHome.isBlank() ? Path.of(System.getProperty("user.home"), ".local", "share") : Path.of(dataHome);
		return base.resolve("applications").resolve(WaylandIconFix.MOD_ID);
	}

	/** NoDisplay keeps these entries out of the app grid: they only exist to be matched with the game window. */
	private static String desktopEntry(String appId, Path icon) {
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
			""".formatted(escapeValue(icon.toAbsolutePath().toString()), exec(), appId);
	}

	/** Relaunches the same Prism Launcher instance if an entry is opened, e.g. from a pinned dock icon. */
	private static String exec() {
		// Prism Launcher passes the instance id to the game in INST_ID.
		String instanceId = System.getenv("INST_ID");
		return instanceId == null || instanceId.isBlank() ? "prismlauncher" : "prismlauncher --launch " + quoteExecArgument(instanceId);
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
		float x = Float.parseFloat(numbers[0]);
		float y = Float.parseFloat(numbers[1]);
		float width = Float.parseFloat(numbers[2]);
		float height = Float.parseFloat(numbers[3]);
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
