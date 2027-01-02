package wayfarer.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/** What the AI has got from {@code take_picture}. */
record TakenPicture(String text, BufferedImage image) {
	/** Design choice, from 0 for black to 1: more than concrete differs in itself, and less than the lines around the block at which one aims, which vanilla draws in black. */
	private static final double ALIKE = 0.15;

	/** How a part of a picture looks, by its color alone, because a wall is darker on some sides than on others. */
	enum Paint {
		RED(hsb -> isHue(hsb, 0) && hsb[1] > 0.5),
		YELLOW(hsb -> isHue(hsb, 45) && hsb[1] > 0.5),
		LIME(hsb -> isHue(hsb, 90) && hsb[1] > 0.5),
		BLUE(hsb -> isHue(hsb, 237) && hsb[1] > 0.5),
		GRAY(hsb -> hsb[1] < 0.1);

		/** Design choice, in degrees: the colors above are at least 45 apart, and a picture as a JPEG file is a little off. */
		private static final double NEAR = 20;

		private final Predicate<float[]> has;

		Paint(Predicate<float[]> has) {
			this.has = has;
		}

		private static boolean isHue(float[] hsb, double degrees) {
			return Math.abs(Math.IEEEremainder(hsb[0] * 360 - degrees, 360)) < NEAR;
		}
	}

	static TakenPicture await(ClientGameTestContext ctx, CompletableFuture<HttpResponse<String>> call) {
		while (!call.isDone()) ctx.waitTick();
		JsonArray content = JsonParser.parseString(call.join().body()).getAsJsonObject().getAsJsonObject("result").getAsJsonArray("content");
		String text = content.get(0).getAsJsonObject().get("text").getAsString();
		if (content.size() != 2) throw new AssertionError("there should be a picture after the text: " + text);
		JsonObject picture = content.get(1).getAsJsonObject();
		if (!picture.get("type").getAsString().equals("image") || !picture.get("mimeType").getAsString().equals("image/jpeg"))
			throw new AssertionError("there should be a JPEG picture after the text: " + text);
		try {
			return new TakenPicture(text, ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(picture.get("data").getAsString()))));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** That all of it is this color, so that nothing else is in the picture. */
	void expectOnly(Paint paint, String when) {
		expectAll(paint.has, when + ": all of it should be " + paint);
	}

	/** The same, and that all of it is about as bright as the middle, so that there are no lines on it either. */
	void expectPlain(Paint paint, String when) {
		float bright = at(x(0), y(0))[2];
		expectAll(paint.has.and(color -> Math.abs(color[2] - bright) < ALIKE), when + ": all of it should be " + paint + " and as bright as the middle");
	}

	private void expectAll(Predicate<float[]> has, String expected) {
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (!has.test(at(x, y))) throw new AssertionError(expected + ", but " + what(x, y));
			}
		}
	}

	/** That it has this color there, see {@link #has}. */
	void expect(Paint paint, int right, int down, String when) {
		if (!has(paint, right, down)) throw new AssertionError(when + ": " + what(x(right), y(down)) + ", but it should be " + paint + " there");
	}

	/**
	 * Whether it has this color there.
	 *
	 * @param right so many parts of a hundred of the height away from the middle, or to the left when it is negative
	 * @param down  the same downward
	 */
	boolean has(Paint paint, int right, int down) {
		return paint.has.test(at(x(right), y(down)));
	}

	private int x(int right) {
		return image.getWidth() / 2 + right * image.getHeight() / 100;
	}

	private int y(int down) {
		return image.getHeight() / 2 + down * image.getHeight() / 100;
	}

	private String what(int x, int y) {
		return "the picture of " + image.getWidth() + " by " + image.getHeight() + " has #%06x at ".formatted(image.getRGB(x, y) & 0xFFFFFF) + x + "," + y;
	}

	private float[] at(int x, int y) {
		int rgb = image.getRGB(x, y);
		return Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
	}
}
