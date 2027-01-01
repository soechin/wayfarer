package wayfarer.core.nav;

import java.util.Comparator;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where to go first for a player who stands where no route begins: on something too narrow or too high for a floor, such as a stalagmite, a fence or a chest,
 * or only on its edge, or under a ceiling that is too low.
 */
public final class StepDown {
	private StepDown() {
	}

	/**
	 * The best place right below or beside them that they get to without a jump and without being hurt, or null: rather away from danger, then rather high, then
	 * near. The one below is for whoever stands on the edge of something, with the middle of the body over a floor.
	 *
	 * @param taken whether something that is no block is where the body would be, such as the shulker that holds them up
	 */
	public static Pos from(Grid grid, Motion m, Predicate<Pos> taken) {
		return Stream.concat(Stream.of(m.feet()), m.feet().beside().stream()).map(side -> highest(grid, side.up(1), m.y())).filter(Objects::nonNull)
			.filter(taken.negate()).min(Comparator.<Pos>comparingDouble(pos -> Danger.factor(grid, pos)).thenComparingDouble(pos -> -grid.floor(pos)).thenComparingDouble(m::distance)).orElse(null);
	}

	/** Whether they stand there. */
	public static boolean isDown(Grid grid, Motion m, Pos to) {
		return m.onGround() && m.over(to) && Body.isLevel(m.y() - grid.floor(to));
	}

	/** The way to look to go there. */
	public static float yaw(Motion m, Pos to) {
		return Walker.yaw(m.toMiddleX(to, Gap.WHOLE), m.toMiddleZ(to, Gap.WHOLE));
	}

	/** The first floor from there on down in this column, or null when they do not get to it from height {@code y}. */
	private static Pos highest(Grid grid, Pos top, double y) {
		for (Pos pos = top; pos.y() >= y - Body.MAX_DROP - 1; pos = pos.down(1)) {
			Place place = grid.place(pos);
			if (place == null || place.floor() > y + Body.STEP_HEIGHT) continue;
			boolean gets = y - place.floor() <= Body.MAX_DROP && grid.open(place.room(Math.max(y, place.floor())));
			return gets && !grid.hurts(pos) ? pos : null;
		}
		return null;
	}
}
