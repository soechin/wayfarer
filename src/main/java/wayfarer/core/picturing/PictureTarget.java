package wayfarer.core.picturing;

import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * What the AI wants to see in a picture, and from where.
 *
 * @param middle the block in the middle of the picture
 * @param up     how many blocks the camera is above the eyes of the player; 0 is at their eyes
 */
public record PictureTarget(Pos middle, int up) {
	/**
	 * Design choice: as high as a block of the ground is still 5 pixels wide, which is enough to tell its color. Derived: vanilla's usual field of view is 70
	 * degrees high ({@code Options.fov}), so straight down the picture shows 2 * 64 * tan(35°) = 90 blocks in its 480 pixels. Cost: what is larger takes several
	 * pictures.
	 */
	public static final int MAX_UP = 64;

	/** @param up null when the AI has left it out */
	public static PictureTarget of(Pos middle, Integer up) {
		return new PictureTarget(middle, up == null ? 0 : up);
	}

	/** Why there is no such picture, or null. */
	public ToolResult refusal() {
		if (up >= 0 && up <= MAX_UP) return null;
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "up must be 0 to " + MAX_UP);
	}

	/** Whether the camera is away from the player, who can be seen in the picture then. */
	public boolean isFromAbove() {
		return up > 0;
	}

	/** The error when the camera would be in a block that one cannot look through. */
	public static ToolResult blocked(String block) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "the camera would be inside " + block,
			"call take_picture again with another up; without up, the picture is from your eyes");
	}
}
