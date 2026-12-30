package wayfarer.core.mining;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * A tunnel through ground or rock that the player digs row after row in one direction. All of its floor is at one height, and it is never dug.
 *
 * @param end   the last place in the middle of its floor: from there the player digs the next row
 * @param x     how far east the next row is from there, 1, 0 or -1
 * @param z     the same for the south
 * @param begun whether something of the next row was dug already
 */
public record Tunnel(Pos end, int x, int z, boolean begun) {
	/**
	 * How wide and how high it is. Design choice: a square one, all of whose row the player reaches from the middle of it. Derived: the middle of its farthest
	 * block is 1.8 away from the eyes (1 ahead, 1 aside, 1.12 down), and the hand reaches 4.5. Cost: whole rows take up to 8 blocks more than were asked for.
	 */
	public static final int SIDE = 3;
	/** How many blocks a row has. */
	static final int ROW = SIDE * SIDE;

	/** Those that begin in this place, one in each direction. */
	static List<Tunnel> from(Pos place) {
		return place.beside().stream().map(side -> new Tunnel(place, side.x() - place.x(), side.z() - place.z(), false)).toList();
	}

	/** The one that begins at the foot of so many stairs which lead down in its direction. */
	Tunnel below(int stairs) {
		return new Tunnel(end.offset(x * stairs, -stairs, z * stairs), x, z, false);
	}

	/** The same once a block of the next row is gone. */
	public Tunnel begin() {
		return new Tunnel(end, x, z, true);
	}

	/** The same once the next row is gone. */
	public Tunnel next() {
		return new Tunnel(end.offset(x, 0, z), x, z, false);
	}

	/** The places of the next row, from the floor up. */
	public List<Pos> row() {
		List<Pos> row = new ArrayList<>();
		for (int up = 0; up < SIDE; up++) row.addAll(across(up));
		return row;
	}

	/** Those of the next row that are so high above the floor. */
	private List<Pos> across(int up) {
		return IntStream.rangeClosed(-SIDE / 2, SIDE / 2).mapToObj(aside -> end.offset(x + z * aside, up, z + x * aside)).toList();
	}

	/** Whether nothing of the next row is left. */
	public boolean isThrough(Rock rock) {
		return row().stream().allMatch(pos -> rock.spot(pos) == Rock.Spot.FREE);
	}

	/**
	 * Whether the player digs the next row. Design choice: when most of what is there is of the kind, so that a tunnel goes on through a little of something
	 * else, but not where the kind ends. What was begun is finished. Cost: the last blocks of the kind can stay behind other ones.
	 */
	public boolean goesOn(Rock rock) {
		return begun ? mayDig(rock) && !isThrough(rock) : worth(rock) > 0;
	}

	/** How many blocks of the kind the next row brings, or 0 when it is not to be dug or most of it is something else. */
	int worth(Rock rock) {
		if (!mayDig(rock) || cutsAWay(rock)) return 0;
		int wanted = count(rock, Rock.Spot.WANTED);
		return wanted > count(rock, Rock.Spot.OTHER) ? wanted : 0;
	}

	/**
	 * Whether there is a floor below all of the next row, and nothing in it that has to stay. Design choice: a row is dug as a whole or not at all, so that
	 * the tunnel stays even and keeps away from water and lava. Cost: one block that has to stay ends the tunnel.
	 */
	private boolean mayDig(Rock rock) {
		return across(-1).stream().allMatch(rock::isFloor) && count(rock, Rock.Spot.KEPT) == 0;
	}

	/**
	 * Whether the next row would take away the floor of a cave or of an earlier tunnel, so that whoever walks there comes to a step too high to get up again.
	 * Derived: a jump gets up one block, so only the lowest blocks of the row may be such a floor. On open ground there is a way around. Cost: the tunnel has to
	 * begin one block deeper, below that floor.
	 */
	private boolean cutsAWay(Rock rock) {
		return IntStream.range(1, SIDE).anyMatch(up -> across(up).stream().anyMatch(rock::isCaveFloor));
	}

	private int count(Rock rock, Rock.Spot spot) {
		return (int) row().stream().filter(pos -> rock.spot(pos) == spot).count();
	}

	/** How many blocks of the kind are in the next row, whether they may be dug or not. */
	int kind(Rock rock) {
		return (int) row().stream().filter(rock::isKind).count();
	}

	/** Whether the last one of the stairs that lead down to its beginning can be dug: the player comes from one block higher. */
	boolean isBelowAStair(Rock rock) {
		return rock.isFloor(end.down(1)) && IntStream.range(0, SIDE).noneMatch(up -> rock.spot(end.up(up)) == Rock.Spot.KEPT);
	}
}
