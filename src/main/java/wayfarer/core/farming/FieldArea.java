package wayfarer.core.farming;

import wayfarer.core.building.LevelArea;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.result.ToolResult;

/**
 * Where {@code farm} works.
 *
 * @param ground the blocks that the crops stand on, one layer of them
 */
public record FieldArea(Box ground) {
	/** Design choice: as large as what {@code level_ground} makes flat in one call. Cost: a larger field takes several areas. */
	public static final int MAX_SIDE = LevelArea.MAX_SIDE;

	/** The area between two corners, seen from above. Along x and along z either of them can be the lower one. */
	public static FieldArea of(int x1, int z1, int x2, int z2, int y) {
		return new FieldArea(Box.between(x1, y, z1, x2, y, z2));
	}

	/** Why the AI cannot mean an area like that, whatever is there, or null. */
	public static ToolResult refusal(int x1, int z1, int x2, int z2) {
		return LevelArea.tooWide(x1, z1, x2, z2, "farm");
	}

	/**
	 * Whether anyone who stands there can be right beside something in the area, seen from above: in it, or in the row of blocks around it. Much faster than to
	 * look at each of its places, for a search that goes over thousands of places to stand.
	 */
	public boolean isBeside(Pos place) {
		return place.x() >= ground.x1() - 1 && place.x() <= ground.x2() + 1 && place.z() >= ground.z1() - 1 && place.z() <= ground.z2() + 1;
	}

	/** The places right on the ground, where the crops are. */
	public Box crops() {
		return ground.moved(0, 1, 0);
	}
}
