package wayfarer.core.picturing;

/** How large the picture is that the AI gets, in pixels. */
public record PictureSize(int width, int height) {
	/**
	 * Design choice: as many pixels as 854 by 480 have, the size of the window when the game starts for the first time. Derived: a picture costs the AI one token
	 * for each square of 28 pixels (platform.claude.com/docs/en/build-with-claude/vision), so this is about 560 tokens, as much as a long reply in words, and 1,900
	 * at 1600 by 900. Measured: Claude told the blocks, trees and houses in such pictures apart. Cost: small things far away cannot be made out.
	 */
	static final int MAX_PIXELS = 854 * 480;

	/** That of a picture of the whole window, in the same shape. A small window is not made larger. */
	public static PictureSize of(int width, int height) {
		double scale = Math.min(1, Math.sqrt((double) MAX_PIXELS / ((double) width * height)));
		return new PictureSize(scaled(width, scale), scaled(height, scale));
	}

	private static int scaled(int length, double scale) {
		return Math.max(1, (int) (length * scale));
	}
}
