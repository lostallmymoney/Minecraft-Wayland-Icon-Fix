package io.github.lostallmymoney.waylandiconfix;

import static io.github.lostallmymoney.waylandiconfix.WaylandIconFix.LOGGER;

import com.github.weisj.jsvg.SVGDocument;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Sets an SVG as the GLFW window icon. GNOME ignores it, but other desktops use it (e.g. KDE on X11, Windows). */
public final class WindowIcon {
	private static final int[] SIZES = {16, 32, 48, 128, 256};

	private WindowIcon() {
	}

	/**
	 * Returns false if no icon was set. GLFW only supports window icons on X11 and Windows. On Wayland the call raises
	 * a GLFW error, which Minecraft treats as fatal while it sets up the window.
	 */
	public static boolean set(long window, Path svg) {
		int platform = GLFW.glfwGetPlatform();
		if (platform != GLFW.GLFW_PLATFORM_X11 && platform != GLFW.GLFW_PLATFORM_WIN32) {
			return false;
		}
		SVGDocument document = SvgRenderer.load(svg);
		if (document == null) {
			return false;
		}
		List<ByteBuffer> pixelBuffers = new ArrayList<>();
		try (MemoryStack stack = MemoryStack.stackPush()) {
			GLFWImage.Buffer images = GLFWImage.malloc(SIZES.length, stack);
			for (int i = 0; i < SIZES.length; i++) {
				ByteBuffer pixels = toRgba(SvgRenderer.render(document, SIZES[i]));
				pixelBuffers.add(pixels);
				images.position(i).width(SIZES[i]).height(SIZES[i]).pixels(pixels);
			}
			GLFW.glfwSetWindowIcon(window, images.position(0));
			return true;
		} catch (RuntimeException e) {
			LOGGER.error("Failed to set the window icon to {}", svg, e);
			return false;
		} finally {
			pixelBuffers.forEach(MemoryUtil::memFree);
		}
	}

	/** GLFW wants RGBA bytes; BufferedImage gives ARGB ints. The returned buffer must be freed with memFree. */
	private static ByteBuffer toRgba(BufferedImage image) {
		int[] argb = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
		ByteBuffer rgba = MemoryUtil.memAlloc(argb.length * 4);
		for (int pixel : argb) {
			rgba.put((byte) (pixel >> 16)).put((byte) (pixel >> 8)).put((byte) pixel).put((byte) (pixel >>> 24));
		}
		return rgba.flip();
	}
}
