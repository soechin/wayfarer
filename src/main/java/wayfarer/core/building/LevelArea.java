package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * Where {@code level_ground} works.
 *
 * @param floor the blocks to stand on afterwards, one layer of them
 * @param free  what gets free right above them
 */
public record LevelArea(Box floor, Box free) {
	/**
	 * Design choice: enough for a house with a yard around it. Derived from {@link BuildRules#MAX_LEFT}: in all of it, not quite 4 full layers can be dug. Cost: a
	 * larger place takes several areas.
	 */
	public static final int MAX_SIDE = 32;
	/** Design choice: as high as it is wide, so that a tall tree fits in. Cost: a higher hill takes several areas, the highest part first. */
	public static final int MAX_HEIGHT = 32;
	private static final String TOOL = "level_ground";

	/**
	 * The area between two corners, seen from above. Along x and along z either of them can be the lower one.
	 *
	 * @param y      the height of the floor
	 * @param height how many layers above it get free
	 */
	public static LevelArea of(int x1, int z1, int x2, int z2, int y, int height) {
		return new LevelArea(Box.between(x1, y, z1, x2, y, z2), Box.between(x1, y + 1, z1, x2, y + height, z2));
	}

	/** Why the AI cannot mean an area like that, whatever is there, or null. */
	public static ToolResult refusal(int x1, int z1, int x2, int z2, int height) {
		if (height < 1 || height > MAX_HEIGHT) {
			return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "height=" + height + ", and it can be from 1 to " + MAX_HEIGHT,
				height < 1 ? "write how many blocks above the floor are to be free, such as 3 for a room" : "begin with the highest " + MAX_HEIGHT
					+ " blocks: call level_ground with a higher floor_y first, then again for what is below");
		}
		return tooWide(x1, z1, x2, z2, TOOL);
	}

	/**
	 * Why the area is too large as it is seen from above, or null.
	 *
	 * @param tool the name of the tool that works on it
	 */
	public static ToolResult tooWide(int x1, int z1, int x2, int z2, String tool) {
		long alongX = Math.abs((long) x2 - x1) + 1;
		long alongZ = Math.abs((long) z2 - z1) + 1;
		return alongX <= MAX_SIDE && alongZ <= MAX_SIDE ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the area is " + alongX + " by " + alongZ
			+ " blocks, and at most " + MAX_SIDE + " by " + MAX_SIDE + " are allowed", inParts(tool));
	}

	/** The next step for an area that is too large. */
	private static String inParts(String tool) {
		return "call " + tool + " once for each part of the area";
	}

	/** Why so much cannot be left to do, or null. */
	public static ToolResult tooMuch(int left) {
		return left <= BuildRules.MAX_LEFT ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there are " + left + " blocks to dig and to place, and at most "
			+ BuildRules.MAX_LEFT + " are allowed in one area", inParts(TOOL));
	}

	/** The floor together with what gets free. */
	public Box all() {
		return new Box(floor.x1(), floor.y1(), floor.z1(), free.x2(), free.y2(), free.z2());
	}

	/** Whether that place is one of those that get free. */
	public boolean frees(Pos place) {
		return place.x() >= free.x1() && place.x() <= free.x2() && place.y() >= free.y1() && place.y() <= free.y2() && place.z() >= free.z1() && place.z() <= free.z2();
	}
}
