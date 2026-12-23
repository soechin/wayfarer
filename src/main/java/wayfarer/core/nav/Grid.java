package wayfarer.core.nav;

/** The world as the path finder sees it. The game reads real blocks; tests draw their own. */
@FunctionalInterface
public interface Grid {
	Cell cell(int x, int y, int z);

	default Cell cell(Pos p) {
		return cell(p.x(), p.y(), p.z());
	}

	/**
	 * The same world for a player who sets out with the feet in {@code feet}. When that is in a nether portal, they are in it already, so the
	 * portal is room for their body there, and they can walk out of it. The rest of it stays avoided.
	 */
	default Grid leaving(Pos feet) {
		return (x, y, z) -> {
			Cell cell = cell(x, y, z);
			return x == feet.x() && z == feet.z() && cell.kind() == Cell.Kind.PORTAL ? Cell.OPEN : cell;
		};
	}

	/** The place to stand with feet in {@code p}, or null if there is no floor for them; there may be no room above it. */
	default Place place(Pos p) {
		return Place.of(p, cell(p), cell(p.down(1)));
	}

	/** The height of the feet in {@link #place}, or NaN without a floor. */
	default double floor(Pos p) {
		Place place = place(p);
		return place == null ? Double.NaN : place.floor();
	}

	/** Whether a body with its feet at height {@code feet} has room above the floor of {@code place}. */
	default boolean fits(Place place, double feet) {
		Pos p = place.pos();
		for (int y = (int) Math.ceil(place.floor()); y < feet + Body.HEIGHT; y++) {
			if (cell(p.x(), y, p.z()).kind() != Cell.Kind.OPEN) return false;
		}
		return true;
	}

	/** Whether the player can stand with feet in {@code p}: a floor, and room for the body above it. */
	default boolean standable(Pos p) {
		Place place = place(p);
		return place != null && fits(place, place.floor());
	}

	/**
	 * Where a player whose feet are in {@code p} belongs: to the same block, or to a place hardly higher or lower. On the
	 * lower half of stairs that is the block above. Beside a slab or a dirt path, a higher neighbor can hold the body up,
	 * so that the feet are in the block above it.
	 */
	default Pos nearestPlace(Pos p) {
		if (cell(p).kind() == Cell.Kind.STAIRS) return p.up(1);
		boolean justBelow = place(p) == null && p.y() - floor(p.down(1)) <= Body.STEP_HEIGHT;
		return justBelow ? p.down(1) : p;
	}

	/** Whether {@code p} can hold up a player with the feet at this height, rather than the edge of a higher block beside it. */
	default boolean holds(Pos p, double feet) {
		return standable(p) && feet - floor(p) <= Body.STEP_HEIGHT;
	}

	/**
	 * Where a player with the feet in {@code feet} starts to walk: there, or on the block that holds the body up when its edge
	 * does so beside a lower floor. From there the walk comes down slowly, as from any ledge.
	 *
	 * @param y      the exact height of the feet
	 * @param ground the block that holds the player up, or null if there is none
	 */
	default Pos start(Pos feet, double y, Pos ground) {
		Pos here = nearestPlace(feet);
		// A fall of a single tick, such as from grass onto a dirt path, does not carry the player anywhere.
		boolean down = standable(here) && Body.fallTicks(y - floor(here)) <= 1;
		if (down || ground == null) return here;
		Pos held = placeOn(ground);
		return standable(held) ? held : here;
	}

	/** The place of a player held up by the block {@code ground}, wherever the feet are: in a partial block itself, otherwise above. */
	default Pos placeOn(Pos ground) {
		return place(ground) == null ? ground.up(1) : ground;
	}
}
