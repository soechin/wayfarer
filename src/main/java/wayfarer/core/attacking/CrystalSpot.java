package wayfarer.core.attacking;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * From where the player hits an end crystal on its pillar by hand, and the way up to there. They stand on a block of their own, with the feet as high as the crystal
 * begins, and another block lies between them and it. That one hides the whole body from the middle of the explosion, which is at the bottom of the crystal, and
 * the player looks over it at the upper half. Measured in the game on pillars of three sizes, with 4 kinds of blocks and up to 0.2 blocks beside the middle: each of
 * 36 explosions cost 1 health, and the block under the feet stayed. Without the block in between, each of 9 was deadly.
 *
 * @param crystal the block where it begins
 * @param stand   where the player hits it
 * @param foot    where they begin to place blocks under their feet
 * @param top     where these end: beside the top of the pillar, or at {@code stand} when that is not above the pillar
 */
public record CrystalSpot(Pos crystal, Pos stand, Pos foot, Pos top) {
	/**
	 * Derived: how far away the player stands, in blocks. The crystal is 2 wide (vanilla: {@code EntityTypes.END_CRYSTAL}), so from there it is 2 from their eyes, of
	 * the 3 that they reach, and there is room for a block in between.
	 */
	private static final int AWAY = 3;
	/** Vanilla: the largest pillar reaches 5 blocks from its middle ({@code EndSpikeFeature.SpikeCacheLoader}). Beside it is the first room for blocks. */
	private static final int FARTHEST = 6;
	/** How much room a player needs who jumps to place a block under their feet: their own two blocks, and one more. */
	private static final int ROOM = 3;
	/** Vanilla: the crystal on the highest pillar begins at 104 ({@code EndSpikeFeature.SpikeCacheLoader}), and the end at 0. */
	private static final int DEEPEST = 104;

	/** All that there are in this world: one to each side at most. */
	public static List<CrystalSpot> around(Grid grid, Pos crystal) {
		return crystal.beside().stream().map(side -> toSide(grid, crystal, side.x() - crystal.x(), side.z() - crystal.z())).filter(Objects::nonNull).toList();
	}

	private static CrystalSpot toSide(Grid grid, Pos crystal, int dx, int dz) {
		Pos stand = crystal.offset(AWAY * dx, 0, AWAY * dz);
		CrystalSpot onTop = new CrystalSpot(crystal, stand, stand.down(1), stand.down(1));
		if (!isRoom(grid, onTop.near()) || !holdsCover(grid, onTop.cover())) return null;
		for (int out = AWAY; out <= FARTHEST; out++) {
			Pos rim = crystal.offset(out * dx, -1, out * dz);
			if (!isRoom(grid, rim)) return null;
			if (isFull(grid, rim.down(1))) continue;
			Pos foot = rim;
			while (isFree(grid, foot.down(1)) && rim.y() - foot.y() < DEEPEST) foot = foot.down(1);
			return grid.standable(foot) ? new CrystalSpot(crystal, stand, foot, out == AWAY ? stand : rim) : null;
		}
		return null;
	}

	/** Whether the cover is there, or can be placed on something, with one more below it at most. */
	private static boolean holdsCover(Grid grid, Pos cover) {
		return IntStream.rangeClosed(0, 2).anyMatch(down -> isFull(grid, cover.down(down)));
	}

	private static boolean isRoom(Grid grid, Pos feet) {
		return IntStream.range(0, ROOM).allMatch(up -> isFree(grid, feet.up(up)));
	}

	private static boolean isFree(Grid grid, Pos block) {
		return grid.cell(block).equals(Cell.OPEN);
	}

	private static boolean isFull(Grid grid, Pos block) {
		return grid.cell(block).equals(Cell.SOLID);
	}

	/** The same for a player who is on the pillar already. */
	public CrystalSpot onTop() {
		return new CrystalSpot(crystal, stand, near(), near());
	}

	/** The place right below {@link #stand}, from which the player gets at what is around {@link #cover}. */
	public Pos near() {
		return stand.down(1);
	}

	/** The block that hides the player. */
	public Pos cover() {
		return stand.offset(Integer.signum(crystal.x() - stand.x()), 0, Integer.signum(crystal.z() - stand.z()));
	}

	/** What has to go so that the player sees the crystal over the cover, and the cover has room, such as the iron bars of a cage. */
	public List<Pos> toDig(Grid grid) {
		return Stream.of(cover().up(1), cover()).filter(block -> !isFree(grid, block) && !(block.equals(cover()) && isFull(grid, block))).toList();
	}

	/** What the player has to place in front of them, in that order: what the cover lies on, and the cover. */
	public List<Pos> toPlace(Grid grid) {
		return Stream.of(cover().down(1), cover()).filter(block -> block.equals(cover()) ? !isFull(grid, block) : isFree(grid, block)).toList();
	}

	/** Whether the player in that place is on the way up, or can begin with it there. */
	public boolean isOnTheWay(Pos place) {
		return place.sameColumn(foot) && place.y() >= foot.y() && place.y() <= top.y();
	}

	/** How many blocks the player needs under their feet, the one below {@link #stand} included. */
	public int height() {
		return top.y() - foot.y() + (top.equals(stand) ? 0 : 1);
	}
}
