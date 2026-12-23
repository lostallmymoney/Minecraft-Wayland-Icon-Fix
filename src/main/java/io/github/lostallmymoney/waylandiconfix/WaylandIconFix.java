package io.github.lostallmymoney.waylandiconfix;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod entrypoint.
 *
 * <p>GNOME ignores the icon Minecraft sets on its window. It shows the icon of the desktop entry whose
 * StartupWMClass matches the window's WM_CLASS (X11) or app_id (Wayland). This mod writes one desktop entry per
 * icon ({@link DesktopEntries}), copies the selected icon's entry into place as {@code Minecraft.desktop}, and
 * gives the game window the app id "Minecraft".
 */
public class WaylandIconFix implements PreLaunchEntrypoint {
	public static final String MOD_ID = "wayland-icon-fix";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/**
	 * Runs before Minecraft starts loading, several seconds before its window is created, so GNOME has already
	 * picked up the desktop entries when the window appears. Nothing here may load Minecraft classes.
	 */
	@Override
	public void onPreLaunch() {
		IconFolder.installBundledIcons();
		DesktopEntries.sync(IconFolder.list());
	}

	/** Selects the next icon and copies its entry into place. Called by the title-screen {@link IconButton}. */
	public static void switchToNextIcon() {
		String icon = IconFolder.selectNext();
		if (icon == null) {
			return;
		}
		DesktopEntries.sync(IconFolder.list());
	}
}
