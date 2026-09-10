package io.github.lostallmymoney.waylandiconfix;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod entrypoint.
 *
 * <p>GNOME ignores the icon Minecraft sets on its window. It shows the icon of the desktop entry whose
 * StartupWMClass matches the window's WM_CLASS (X11) or app_id (Wayland). This mod writes one desktop entry per
 * icon ({@link DesktopEntries}) and gives the game window the app id of the selected icon.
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

	/** Switches the running game to the next icon. Called by the title-screen {@link IconButton}. */
	public static void switchToNextIcon(long window) {
		String icon = IconFolder.selectNext();
		if (icon == null) {
			return;
		}
		// Syncing again also creates entries for SVGs added while the game is running.
		DesktopEntries.sync(IconFolder.list());
		WindowIcon.set(window, IconFolder.path(icon));
		X11WindowClass.setInstanceName(window, DesktopEntries.appId(icon));
	}
}
