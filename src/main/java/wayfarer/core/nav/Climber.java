package wayfarer.core.nav;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Climbs along a part of a route on which each step is one of those of {@link Climb}, from where the player stands or hangs to a floor, or to where they are to
 * hang, as below a closed trapdoor. Jump takes them up, without a key they slide down, and sneak holds them on a ladder and lets them down through scaffolding. They keep to the middle of what is free, because whoever pushes
 * against something there goes up. They look at what they climb, and step to the sides and back from there.
 */
final class Climber implements Follower {
	/**
	 * Derived: how much higher than a floor beside the ladder the feet may be when the player steps off to it, for the head to fit under a ceiling two blocks above
	 * that floor (0.2), and how much higher than the bottom of the block that they are to hang in, for it to be out of a trapdoor right above. They slide less than that
	 * in a tick, {@link Climb#SLIDE}, so there is always one in which it fits.
	 */
	private static final double HEADROOM = Math.ceil(Body.HEIGHT) - Body.HEIGHT;

	/** Derived: how much of a push at least goes where it should, because one of the 8 directions of the keys is at most 22.5 degrees off. */
	private static final double AIM = Math.cos(Math.PI / 8);

	private final Grid grid;
	/** From where they are at first to the end. */
	private final List<Pos> places;
	/** The index of the one that they climb to. */
	private int next;
	private int ticksOnStep;

	/** @param places only one when the player hangs there already */
	Climber(Grid grid, List<Pos> places) {
		this.grid = grid;
		this.places = places;
		next = Math.min(1, places.size() - 1);
	}

	@Override
	public Walker.Move tick(Motion m) {
		int reached = places.subList(0, places.size() - 1).lastIndexOf(m.feet());
		if (reached >= next) {
			next = reached + 1;
			ticksOnStep = 0;
		}
		Pos from = places.get(Math.max(0, next - 1));
		Pos to = places.get(next);
		if (next == places.size() - 1 && hangsAtTheEnd(m, from, to)) return end(Walker.State.ARRIVED);
		if (next == places.size() - 1 && m.onGround() && m.over(to) && Math.abs(m.y() - grid.floor(to)) < Walker.EPSILON) return end(Walker.State.ARRIVED);
		if (grid.breath().barAny(from, places.subList(next, places.size()))) return end(Walker.State.IN_BREATH);
		if (++ticksOnStep > Walker.STEP_TICKS + Walker.fallTicks(List.of(from, to))) return end(Walker.State.STUCK);
		if (m.over(from) ? !Climb.leads(grid, from, to) : !grid.standable(to) && !grid.hangs(to)) return end(Walker.State.WAY_CHANGED);
		if (!m.over(from) && !m.over(to) || m.y() < Math.min(from.y(), to.y()) - Body.CLIMB) return end(Walker.State.OFF_ROUTE);
		if (!from.sameColumn(to)) return grid.hangs(from) ? stepOff(m, from, to) : stepOn(m, from, to);
		Gap free = Gap.of(grid, List.of(from, from.up(1), to, to.up(1)));
		return to.y() > from.y() ? steer(m, from, to, free, m.y() < to.y(), false) : comeDown(m, from, to, free);
	}

	/** Whether they are where they are to hang. Whoever comes from above gets the head out of the block two above that one first. */
	private boolean hangsAtTheEnd(Motion m, Pos from, Pos to) {
		return m.feet().equals(to) && !grid.standable(to) && grid.cell(to).isClimbable() && (to.y() >= from.y() || m.y() - to.y() < HEADROOM);
	}

	/** From a floor to the ladder beside it, or over the edge above its top. */
	private Walker.Move stepOn(Motion m, Pos from, Pos to) {
		return comeDown(m, from, to, Gap.of(grid, List.of(to, to.up(1))));
	}

	/** Slides down in the middle of that column. */
	private Walker.Move comeDown(Motion m, Pos from, Pos to, Gap free) {
		Walker.Move move = steer(m, from, to, free, false, false);
		if (move.keys() != Keys.NONE) return move;
		// Once the feet are below the top of the scaffolding, it holds them up no more.
		if (from.sameColumn(to) && grid.cell(to).equals(Cell.SCAFFOLDING) && m.y() >= from.y()) return press(from, to, Keys.NONE, false, true);
		// An edge can hold up a body that is hardly off the middle, and only walking on gets it down.
		return m.onGround() && m.speed() < Body.MIN_SPEED ? press(from, to, toward(m, from, to, free), false, false) : move;
	}

	/** From the ladder to a floor beside it: over its upper edge, or from a height at which the head fits below a ceiling there. */
	private Walker.Move stepOff(Motion m, Pos from, Pos to) {
		Gap free = Gap.at(grid, to);
		double higher = grid.floor(to) - m.y();
		if (m.over(to) || m.onGround()) return steer(m, from, to, free, higher > Body.STEP_HEIGHT, false);
		// There is a wall below the edge, and to push against it does no harm.
		if (grid.floor(to) >= from.y() + 1) return steer(m, from, to, free, higher > 0, false);
		if (higher <= 0 && -higher < HEADROOM) return steer(m, from, to, free, false, true);
		return steer(m, from, from, Gap.of(grid, List.of(from, from.up(1))), higher > 0, false);
	}

	/**
	 * Goes so that they come to rest in the middle of what is free in the column of {@code to}, without a key when they do so anyway, as near as a key gets them. Beside
	 * a ladder that can still be so far off that the body is over the edge on the other side, where the head can get stuck on the way up.
	 */
	private Walker.Move steer(Motion m, Pos from, Pos to, Gap free, boolean jump, boolean sneak) {
		double middleX = to.x() + free.middleX();
		double middleZ = to.z() + free.middleZ();
		boolean fits = Math.abs(m.restX() - middleX) <= free.spareX() + Walker.EPSILON && Math.abs(m.restZ() - middleZ) <= free.spareZ() + Walker.EPSILON;
		boolean restsThere = m.restsFrom(middleX, middleZ) <= m.push() / AIM / 2 / (1 - m.keep()) && (fits || !jump);
		return press(from, to, restsThere ? Keys.NONE : toward(m, from, to, free), jump, sneak);
	}

	/**
	 * The keys that lead there from where they come to rest without any. On the way to another column they first go sideways until the body fits through what is
	 * free there, because the edge of a ladder holds it back.
	 */
	private Keys toward(Motion m, Pos from, Pos to, Gap free) {
		double middleX = to.x() + free.middleX();
		double middleZ = to.z() + free.middleZ();
		boolean fitsX = from.z() == to.z() || !m.over(from) || fits(m.x(), m.restX(), middleX, free.spareX());
		boolean fitsZ = from.x() == to.x() || !m.over(from) || fits(m.z(), m.restZ(), middleZ, free.spareZ());
		double x = fitsZ ? middleX - m.restX() : 0;
		double z = fitsX ? middleZ - m.restZ() : 0;
		float yaw = facing(from, to);
		return Stream.of(Keys.values()).max(Comparator.comparingDouble(keys -> keys.x(yaw) * x + keys.z(yaw) * z)).orElseThrow();
	}

	/** Now or where they come to rest: one push goes farther than the gap beside a ladder is wide. */
	private static boolean fits(double now, double rest, double middle, double spare) {
		return Math.min(Math.abs(now - middle), Math.abs(rest - middle)) <= spare;
	}

	private Walker.Move press(Pos from, Pos to, Keys keys, boolean jump, boolean sneak) {
		return new Walker.Move(Walker.State.WALKING, facing(from, to), keys, jump, sneak, false);
	}

	/** Toward what hangs on a side of what they climb; without anything there, toward where the way leads aside next, or if it does not, as it did before. */
	private float facing(Pos from, Pos to) {
		for (Pos place : List.of(from, to)) {
			Cell cell = grid.cell(place);
			if (cell.isClimbable() && !cell.isWide()) return Walker.yaw(cell.sideX(), cell.sideZ());
		}
		for (int i = next; i < places.size(); i++) if (!places.get(i).sameColumn(from)) return yaw(from, places.get(i));
		for (int i = next - 1; i >= 0; i--) if (!places.get(i).sameColumn(to)) return yaw(places.get(i), to);
		return 0;
	}

	private static float yaw(Pos from, Pos to) {
		return Walker.yaw(to.x() - from.x(), to.z() - from.z());
	}

	private static Walker.Move end(Walker.State why) {
		return new Walker.Move(why, Float.NaN, Keys.NONE, false);
	}

	@Override
	public Way way() {
		int reached = Math.max(0, next - 1);
		List<Way.Spot> ahead = places.subList(reached, places.size()).stream().map(place -> Way.Spot.of(grid, place)).toList();
		return new Way(ahead, Way.Spot.of(grid, places.getLast()), reached, places.size() - 1);
	}

	/** Derived: as for a {@link Walker}, but they do not have to stop at the end. */
	@Override
	public int maxTicks() {
		return (places.size() - 1) * Walker.STEP_TICKS + Walker.fallTicks(places) + 1;
	}
}
