package wayfarer.core.sailing;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

/**
 * A drawn world, seen from above, with x to the right and z down, both from 0 on. The water is at height 0. {@code ~} is water, {@code o} water with a lily pad,
 * {@code #} land as high as the water, {@code H} land that is one block higher, {@code W} land that is two blocks higher, {@code !} a bubble column, and anything else is not loaded.
 */
final class Sea implements Waters {
	private final String[] rows;

	private Sea(String... rows) {
		this.rows = rows;
	}

	static Sea of(String... rows) {
		return new Sea(rows);
	}

	/** Water with land around it. */
	static Sea open(int width, int length) {
		String[] rows = new String[length];
		for (int z = 0; z < length; z++) rows[z] = z == 0 || z == length - 1 ? "#".repeat(width) : "#" + "~".repeat(width - 2) + "#";
		return new Sea(rows);
	}

	private char drawn(int x, int z) {
		return z < 0 || z >= rows.length || x < 0 || x >= rows[z].length() ? ' ' : rows[z].charAt(x);
	}

	Grid land() {
		return (x, y, z) -> switch (drawn(x, z)) {
			case '~', 'o' -> y <= 0 ? Cell.WATER : Cell.OPEN;
			case '!' -> y <= 0 ? Cell.BUBBLES : Cell.OPEN;
			case '#' -> y <= 0 ? Cell.SOLID : Cell.OPEN;
			case 'H' -> y <= 1 ? Cell.SOLID : Cell.OPEN;
			case 'W' -> y <= 2 ? Cell.SOLID : Cell.OPEN;
			default -> Cell.UNLOADED;
		};
	}

	@Override
	public Water at(int x, int y, int z) {
		Pos at = new Pos(x, y, z);
		return Water.of(land().cell(at), true, land().cell(at.up(1)), drawn(x, z) == 'o', land().cell(at.up(2)));
	}
}
