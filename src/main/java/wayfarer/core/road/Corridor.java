package wayfarer.core.road;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

/** Where a road may lead: the columns around the straight line to the target, or around the beginning of it. */
final class Corridor {
	/**
	 * How many blocks to each side of the line a road may lead: a wider corridor only when there is no way in a narrower one.
	 * Measured outside the game on saved terrain, with an experiment that could also place blocks: 4 finds most of the roads there
	 * are, and cheaper ones than a line with less room beside it; without a corridor, the search gets lost in the rock, where it
	 * can dig in every direction. Cost: a cheap way farther to the side is not found, and where there is no way at all, the search
	 * runs once for each of these.
	 */
	static final List<Integer> RADII = List.of(4, 8, 16);

	private final List<Pos> line = new ArrayList<>();
	private final int radius;

	/**
	 * @param length how many steps of the line count, from its beginning
	 * @param radius how many blocks to each side of these, one of {@link #RADII}
	 */
	Corridor(Pos from, Pos to, int length, int radius) {
		this.radius = radius;
		int x = Math.abs(to.x() - from.x());
		int z = Math.abs(to.z() - from.z());
		int doneX = 0;
		int doneZ = 0;
		line.add(from);
		while (doneX + doneZ < Math.min(length, x + z)) {
			// Each step goes the way in which the line is further behind, so that it stays beside the straight one.
			if ((2L * doneX + 1) * z < (2L * doneZ + 1) * x) doneX++;
			else doneZ++;
			line.add(from.offset(Integer.signum(to.x() - from.x()) * doneX, 0, Integer.signum(to.z() - from.z()) * doneZ));
		}
	}

	/** Whether the column of {@code pos} is in it, at any height. */
	boolean contains(Pos pos) {
		return line.stream().anyMatch(on -> Math.abs(pos.x() - on.x()) <= radius && Math.abs(pos.z() - on.z()) <= radius);
	}
}
