package io.github.lostallmymoney.waylandiconfix;

import com.github.weisj.jsvg.SVGDocument;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Square title-screen button that shows the selected icon and switches to the next one when clicked. */
public class IconButton extends Button {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(WaylandIconFix.MOD_ID, "selected_icon");
	private static final int BUTTON_SIZE = 20;
	private static final int ICON_SIZE = 16;

	/** Size in pixels of the uploaded icon texture, or 0 when there is no icon to draw. */
	private int textureSize;

	public IconButton(int x, int y) {
		super(x, y, BUTTON_SIZE, BUTTON_SIZE, Component.literal("Switch window icon"), IconButton::onClick, DEFAULT_NARRATION);
		this.updateIcon();
	}

	private static void onClick(Button button) {
		WaylandIconFix.switchToNextIcon(Minecraft.getInstance().getWindow().handle());
		((IconButton) button).updateIcon();
	}

	/** Renders the selected icon at the current GUI scale, so it is drawn 1:1 with screen pixels. */
	private void updateIcon() {
		Minecraft minecraft = Minecraft.getInstance();
		String icon = IconFolder.selected();
		this.setTooltip(Tooltip.create(Component.literal(tooltipText(icon))));
		SVGDocument document = icon == null ? null : SvgRenderer.load(IconFolder.path(icon));
		if (document == null) {
			minecraft.getTextureManager().release(TEXTURE);
			this.textureSize = 0;
			return;
		}
		int size = ICON_SIZE * minecraft.getWindow().getGuiScale();
		minecraft.getTextureManager().register(TEXTURE, new DynamicTexture(TEXTURE::toString, toNativeImage(SvgRenderer.render(document, size))));
		this.textureSize = size;
	}

	private static String tooltipText(String icon) {
		if (icon == null) {
			return "No icons found";
		}
		// The dock icon can only switch live on X11; a Wayland app_id is fixed once the window exists.
		return GLFW.glfwGetPlatform() == GLFW.GLFW_PLATFORM_WAYLAND ? icon + "\nThe dock shows it after a restart" : icon;
	}

	private static NativeImage toNativeImage(BufferedImage image) {
		NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, image.getWidth(), image.getHeight(), false);
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int argb = image.getRGB(x, y);
				nativeImage.setPixelABGR(x, y, (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16));
			}
		}
		return nativeImage;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		this.extractDefaultSprite(graphics);
		if (this.textureSize > 0) {
			int offset = (BUTTON_SIZE - ICON_SIZE) / 2;
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.getX() + offset, this.getY() + offset, 0, 0,
				ICON_SIZE, ICON_SIZE, this.textureSize, this.textureSize, this.textureSize, this.textureSize);
		}
	}
}
