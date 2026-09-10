package io.github.lostallmymoney.waylandiconfix.mixin;

import com.mojang.blaze3d.platform.DisplayData;
import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.ScreenManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.WindowEventHandler;
import io.github.lostallmymoney.waylandiconfix.DesktopEntries;
import io.github.lostallmymoney.waylandiconfix.IconFolder;
import io.github.lostallmymoney.waylandiconfix.WindowIcon;
import io.github.lostallmymoney.waylandiconfix.X11WindowClass;
import net.minecraft.server.packs.PackResources;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowMixin {
	/**
	 * Gives the window the selected icon's app id (as its X11 WM_CLASS instance name, or its Wayland app_id), so GNOME
	 * matches it to that icon's desktop entry as soon as it appears. GLFW reads these hints in glfwCreateWindow, and
	 * the constructor resets all hints just before, so they are set right before that call.
	 */
	@Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J", remap = false))
	private void waylandIconFix$setAppId(WindowEventHandler eventHandler, ScreenManager screenManager, DisplayData displayData,
			@Nullable String fullscreenVideoMode, String title, CallbackInfo ci) {
		String appId = DesktopEntries.appId(IconFolder.selected());
		switch (GLFW.glfwGetPlatform()) {
			case GLFW.GLFW_PLATFORM_X11 -> X11WindowClass.setCreationHints(appId, title);
			case GLFW.GLFW_PLATFORM_WAYLAND -> GLFW.glfwWindowHintString(GLFW.GLFW_WAYLAND_APP_ID, appId);
			default -> {
			}
		}
	}

	/** Uses the selected icon instead of the vanilla one, for desktops that read window icons. */
	@Inject(method = "setIcon", at = @At("HEAD"), cancellable = true)
	private void waylandIconFix$setSelectedIcon(PackResources packResources, IconSet iconSet, CallbackInfo ci) {
		String icon = IconFolder.selected();
		if (icon != null && WindowIcon.set(((Window) (Object) this).handle(), IconFolder.path(icon))) {
			ci.cancel();
		}
	}
}
