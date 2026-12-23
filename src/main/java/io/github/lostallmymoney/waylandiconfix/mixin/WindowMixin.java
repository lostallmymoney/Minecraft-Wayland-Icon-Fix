package io.github.lostallmymoney.waylandiconfix.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.renderpearl.api.device.GpuBackend;
import io.github.lostallmymoney.waylandiconfix.DesktopEntries;
import io.github.lostallmymoney.waylandiconfix.WaylandIconFix;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public abstract class WindowMixin {
	/**
	 * Gives the game the app id "Minecraft" right before its window is created, replacing vanilla's
	 * "com.mojang.minecraft" identifier. SDL uses the identifier as the window's Wayland app_id and X11 WM_CLASS
	 * instance name, so GNOME matches the window to the Minecraft.desktop entry as soon as it appears. The app
	 * name and version make the WM_CLASS class name "Minecraft-<version>", so tools that recognize Minecraft by
	 * its window class keep working.
	 */
	@Inject(method = "createWindow", at = @At("HEAD"))
	private void waylandIconFix$setAppId(GpuBackend backend, int width, int height, String title,
			CallbackInfoReturnable<Long> cir) {
		String version = FabricLoader.getInstance().getModContainer("minecraft")
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("");
		String appId = DesktopEntries.APP_ID;
		try {
			SDLInit.SDL_SetAppMetadata("Minecraft", version, appId);
			// The metadata identifier alone does not become the Wayland app_id; SDL reads this hint for it.
			SDLHints.SDL_SetHint(SDLHints.SDL_HINT_APP_ID, appId);
		} catch (RuntimeException e) {
			WaylandIconFix.LOGGER.warn("Could not set SDL application metadata", e);
		}
	}
}
