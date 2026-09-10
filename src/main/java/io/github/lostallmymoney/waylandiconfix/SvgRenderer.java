package io.github.lostallmymoney.waylandiconfix;

import static io.github.lostallmymoney.waylandiconfix.WaylandIconFix.LOGGER;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.view.FloatSize;
import com.github.weisj.jsvg.view.ViewBox;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import org.jspecify.annotations.Nullable;

/** Loads and rasterizes SVG files with JSVG. */
public final class SvgRenderer {
	private SvgRenderer() {
	}

	public static @Nullable SVGDocument load(Path svg) {
		try {
			SVGDocument document = new SVGLoader().load(svg.toUri().toURL());
			if (document == null) {
				LOGGER.error("Failed to parse {}", svg);
			}
			return document;
		} catch (IOException | RuntimeException e) {
			LOGGER.error("Failed to load {}", svg, e);
			return null;
		}
	}

	/** Draws the document centered on a transparent size×size image, scaled to fit without distortion. */
	public static BufferedImage render(SVGDocument document, int size) {
		FloatSize documentSize = document.size();
		float scale = size / Math.max(documentSize.width, documentSize.height);
		float width = documentSize.width * scale;
		float height = documentSize.height * scale;
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try {
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			document.render((Component) null, graphics, new ViewBox((size - width) / 2, (size - height) / 2, width, height));
		} finally {
			graphics.dispose();
		}
		return image;
	}
}
