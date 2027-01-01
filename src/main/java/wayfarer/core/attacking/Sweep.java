package wayfarer.core.attacking;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Way.Spot;

import java.util.ArrayList;
import java.util.List;

/** Where an ender dragon that flies hurts whoever is there in each of the coming ticks, to tell whether the player gets out of its way. */
public final class Sweep {
	/** What {@link #touches} answers when it never does. */
	public static final int NEVER = Integer.MAX_VALUE;
	/**
	 * How many ticks before it touches the player they raise the shield. Derived: what they do counts at once here, because {@code late} holds the way to the server
	 * and back already, which {@link Fireball#NOTICE} holds, too. Cost: they stand still for so long.
	 */
	public static final int SHIELD = Fireball.NOTICE - Footwork.SERVER;
	/** Vanilla: a charge is over some ticks after the dragon has come so near to where it flies ({@code DragonChargePlayerPhase.doServerTick}). */
	private static final double NEAR = 10;
	private static final int OVER = 10;
	/** Derived: its wings reach 10.5 blocks away from its middle, and it flies almost a block in a tick, so it is past the player after so long. */
	private static final int PAST = 15;
	/** Design choice: how far ahead to reckon at most. The longest of 7 charges took 99 ticks. Cost: the end of a longer one shows only on the way. */
	private static final int MOST = 150;
	/**
	 * Design choice: how much nearer to the player it may come than foretold. Derived from how far off that is, see {@link DragonFlight}. Cost: they get out of the way
	 * of one that would just have missed them, and still have to raise the shield when it comes even nearer.
	 */
	private static final double MARGIN = 1;
	/** Derived: how many ticks behind one who runs already somebody is who begins to: each tick keeps that part of the speed, see {@link Body#keep}. */
	private static final double BEGINS = Body.keep(true, Body.FRICTION) / (1 - Body.keep(true, Body.FRICTION));

	/**
	 * Where a part of it hurts: so far to each side of a place, and from one height to another.
	 *
	 * @param x how far that is from the middle of the dragon, as the heights
	 */
	public record Reach(double x, double z, double half, double bottom, double top) {
		/** The same for one that has turned by so many degrees, and is there. */
		private Reach at(Spot place, double turned) {
			double sin = Math.sin(Math.toRadians(turned));
			double cos = Math.cos(Math.toRadians(turned));
			return new Reach(place.x() + x * cos - z * sin, place.z() + x * sin + z * cos, half, place.y() + bottom, place.y() + top);
		}

		private boolean touches(Spot feet) {
			double near = half + Body.HALF_WIDTH + MARGIN;
			return Math.abs(feet.x() - x) < near && Math.abs(feet.z() - z) < near && feet.y() < top + MARGIN && feet.y() + Body.HEIGHT > bottom - MARGIN;
		}
	}

	/** From where it was seen last on, one tick after the other. */
	private final List<List<Reach>> ticks;
	/** The first of them that counts for what the player does now. */
	private final int late;

	private Sweep(List<List<Reach>> ticks, int late) {
		this.ticks = ticks;
		this.late = late;
	}

	/**
	 * Of one that charges at a player.
	 *
	 * @param parts  around its middle, as they are when it looks to {@code yaw}
	 * @param target where that player was when it began
	 * @param late   how many ticks later than that what the player does now counts
	 */
	public static Sweep charging(List<Reach> parts, double yaw, DragonFlight flight, Spot target, int late) {
		List<List<Reach>> ticks = new ArrayList<>();
		DragonFlight now = flight;
		ticks.add(at(parts, now.at(), now.yaw() - yaw));
		int since = 0;
		int past = 0;
		for (int t = 1; t <= MOST && past < PAST; t++) {
			if (since > 0) since++;
			if (since > OVER) past++;
			else if (now.distance(target) < NEAR) since++;
			// Nobody knows where it wants to go after that.
			now = now.next(since > OVER ? now.ahead(NEAR) : target);
			ticks.add(at(parts, now.at(), now.yaw() - yaw));
		}
		return new Sweep(ticks, late);
	}

	/** Of one that goes on as it does for so many ticks, because nobody knows where it wants to go. */
	public static Sweep straightOn(List<Reach> parts, Spot from, double dx, double dy, double dz, int late, int ahead) {
		List<List<Reach>> ticks = new ArrayList<>();
		for (int t = 0; t <= late + ahead; t++) ticks.add(at(parts, new Spot(from.x() + t * dx, from.y() + t * dy, from.z() + t * dz), 0));
		return new Sweep(ticks, late);
	}

	private static List<Reach> at(List<Reach> parts, Spot place, double turned) {
		return parts.stream().map(part -> part.at(place, turned)).toList();
	}

	/**
	 * In how many ticks it touches a player who goes that way and stays at its end, or {@link #NEVER}.
	 *
	 * @param way where they go straight to, one after the other; whoever stays goes nowhere
	 */
	public int touches(Spot from, List<Spot> way, boolean sprints) {
		for (int t = 1; late + t < ticks.size(); t++) {
			if (hits(t, along(from, way, gets(t, sprints))) > 0) return t;
		}
		return NEVER;
	}

	/**
	 * How often it touches a player who goes that way. Vanilla: each part of it that hurts does so by itself and in every tick ({@code EnderDragon.aiStep}), and each
	 * time wears off a shield ({@code LivingEntity.hurtServer}).
	 *
	 * @param stops whether they stop {@link #SHIELD} ticks before it touches them, to raise their shield
	 */
	public int hits(Spot from, List<Spot> way, boolean sprints, boolean stops) {
		int touched = touches(from, way, sprints);
		if (touched == NEVER) return 0;
		int last = stops ? Math.max(0, touched - SHIELD) : ticks.size();
		int hits = 0;
		for (int t = 1; late + t < ticks.size(); t++) hits += hits(t, along(from, way, gets(Math.min(t, last), sprints)));
		return hits;
	}

	/** How many parts of it touch whoever is there in that tick. */
	private int hits(int t, Spot feet) {
		int hits = 0;
		for (Reach reach : ticks.get(late + t)) {
			if (reach.touches(feet)) hits++;
		}
		return hits;
	}

	/** How many blocks they get in so many ticks. */
	private static double gets(int ticks, boolean sprints) {
		return Math.max(0, ticks - BEGINS) * (sprints ? Stride.SPRINT : 1) / Body.walkTicks();
	}

	/**
	 * Whether it touches none of these places from now on, whenever the player is there. For whoever is safe where they are and need not hurry. Measured: a dragon that
	 * flew into the ground was slower than foretold, and hit players who had lowered their shield or gone back when it should have been past.
	 */
	public boolean isAwayFrom(List<Spot> places) {
		return ticks.stream().flatMap(List::stream).noneMatch(reach -> places.stream().anyMatch(reach::touches));
	}

	private static Spot along(Spot from, List<Spot> way, double blocks) {
		Spot at = from;
		double left = blocks;
		for (Spot next : way) {
			double far = Math.hypot(next.x() - at.x(), next.z() - at.z());
			if (far > left) {
				double part = left / far;
				return new Spot(at.x() + part * (next.x() - at.x()), at.y() + part * (next.y() - at.y()), at.z() + part * (next.z() - at.z()));
			}
			left -= far;
			at = next;
		}
		return at;
	}
}
