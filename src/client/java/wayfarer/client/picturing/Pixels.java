package wayfarer.client.picturing;

import com.mojang.blaze3d.platform.NativeImage;
import wayfarer.core.picturing.PictureSize;
import wayfarer.core.result.Picture;
import wayfarer.core.result.ToolResult;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;

/**
 * A picture that the game has drawn, in the size that the AI gets.
 *
 * @param colors from the top left, row by row, each as 0xAARRGGBB
 * @param text   what the reply says about it
 */
record Pixels(PictureSize size, int[] colors, String text) {
	/** @param window is closed by this */
	static Pixels of(NativeImage window, String text) {
		PictureSize size = PictureSize.of(window.getWidth(), window.getHeight());
		try (window; NativeImage small = new NativeImage(window.format(), size.width(), size.height(), false)) {
			window.resizeSubRectTo(0, 0, window.getWidth(), window.getHeight(), small);
			return new Pixels(size, small.getPixels(), text);
		}
	}

	/** The reply with the picture as a JPEG file: as a PNG it would be several times as large, and it goes to the AI again with each of its turns. */
	ToolResult reply() {
		BufferedImage image = new BufferedImage(size.width(), size.height(), BufferedImage.TYPE_INT_RGB);
		image.setRGB(0, 0, size.width(), size.height(), colors, 0, size.width());
		ByteArrayOutputStream file = new ByteArrayOutputStream();
		try (MemoryCacheImageOutputStream out = new MemoryCacheImageOutputStream(file)) {
			if (!ImageIO.write(image, "jpg", out)) throw new IOException("this Java cannot write JPEG files");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return ToolResult.ok(text, new Picture("image/jpeg", Base64.getEncoder().encodeToString(file.toByteArray())));
	}
}
