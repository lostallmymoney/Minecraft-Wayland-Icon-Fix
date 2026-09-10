package io.github.lostallmymoney.waylandiconfix;

import static io.github.lostallmymoney.waylandiconfix.WaylandIconFix.LOGGER;
import static org.lwjgl.system.MemoryUtil.memAddress;

import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeX11;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libffi.FFICIF;
import org.lwjgl.system.libffi.LibFFI;
import org.lwjgl.system.linux.DynamicLinkLoader;

/**
 * The game window's X11 WM_CLASS, which holds two names:
 * <ul>
 *   <li>the instance name, set to the selected icon's app id, which GNOME matches to that icon's desktop entry;</li>
 *   <li>the class name, kept as Minecraft's window title (e.g. "Minecraft* 1.21.11") like in vanilla, so tools that
 *   recognize Minecraft by its class name keep working.</li>
 * </ul>
 *
 * <p>GLFW can only set WM_CLASS when a window is created. To switch icons while the game runs, Xlib's
 * XChangeProperty is called through libffi (LWJGL has no binding for it, but bundles libffi). GNOME re-matches a
 * window whenever its WM_CLASS changes, so the dock icon switches immediately.
 */
public final class X11WindowClass {
	// Predefined atoms from X11/Xatom.h.
	private static final long XA_STRING = 31;
	private static final long XA_WM_CLASS = 67;
	private static final int PROP_MODE_REPLACE = 0;

	private static String className = "Minecraft";
	private static long xChangeProperty;
	private static long xFlush;

	private X11WindowClass() {
	}

	/** Sets the WM_CLASS of the window about to be created. Call right before glfwCreateWindow. */
	public static void setCreationHints(String instanceName, String windowTitle) {
		className = windowTitle;
		GLFW.glfwWindowHintString(GLFW.GLFW_X11_INSTANCE_NAME, instanceName);
		GLFW.glfwWindowHintString(GLFW.GLFW_X11_CLASS_NAME, className);
	}

	/** Changes the instance name of an existing window, keeping its class name. Does nothing unless GLFW runs on X11. */
	public static void setInstanceName(long window, String instanceName) {
		if (GLFW.glfwGetPlatform() != GLFW.GLFW_PLATFORM_X11) {
			return;
		}
		try (MemoryStack stack = MemoryStack.stackPush()) {
			if (!loadXlib()) {
				return;
			}
			// int XChangeProperty(Display*, Window, Atom property, Atom type, int format, int mode, const unsigned char* data, int nelements)
			FFICIF signature = FFICIF.malloc(stack);
			PointerBuffer parameterTypes = stack.mallocPointer(8)
				.put(0, LibFFI.ffi_type_pointer.address())
				.put(1, LibFFI.ffi_type_ulong.address())
				.put(2, LibFFI.ffi_type_ulong.address())
				.put(3, LibFFI.ffi_type_ulong.address())
				.put(4, LibFFI.ffi_type_sint32.address())
				.put(5, LibFFI.ffi_type_sint32.address())
				.put(6, LibFFI.ffi_type_pointer.address())
				.put(7, LibFFI.ffi_type_sint32.address());
			if (LibFFI.ffi_prep_cif(signature, LibFFI.FFI_DEFAULT_ABI, LibFFI.ffi_type_sint32, parameterTypes) != LibFFI.FFI_OK) {
				LOGGER.error("Failed to prepare the XChangeProperty call");
				return;
			}
			// The property holds "instance\0class\0"; ASCII(..., true) adds the final NUL.
			ByteBuffer data = stack.ASCII(instanceName + '\0' + className, true);
			long display = GLFWNativeX11.glfwGetX11Display();
			PointerBuffer arguments = stack.mallocPointer(8)
				.put(0, memAddress(stack.longs(display)))
				.put(1, memAddress(stack.longs(GLFWNativeX11.glfwGetX11Window(window))))
				.put(2, memAddress(stack.longs(XA_WM_CLASS)))
				.put(3, memAddress(stack.longs(XA_STRING)))
				.put(4, memAddress(stack.ints(8)))
				.put(5, memAddress(stack.ints(PROP_MODE_REPLACE)))
				.put(6, memAddress(stack.longs(memAddress(data))))
				.put(7, memAddress(stack.ints(data.remaining())));
			LibFFI.ffi_call(signature, xChangeProperty, stack.malloc(Long.BYTES), arguments);
			JNI.invokePI(display, xFlush);
		} catch (RuntimeException | LinkageError e) {
			LOGGER.error("Failed to change the window's WM_CLASS", e);
		}
	}

	private static boolean loadXlib() {
		if (xChangeProperty != 0L && xFlush != 0L) {
			return true;
		}
		// GLFW has already loaded libX11, so this only returns its handle.
		long libX11 = DynamicLinkLoader.dlopen("libX11.so.6", DynamicLinkLoader.RTLD_LAZY);
		if (libX11 == 0L) {
			LOGGER.error("Failed to load libX11.so.6");
			return false;
		}
		xChangeProperty = DynamicLinkLoader.dlsym(libX11, "XChangeProperty");
		xFlush = DynamicLinkLoader.dlsym(libX11, "XFlush");
		return xChangeProperty != 0L && xFlush != 0L;
	}
}
