package wayfarer.core.attacking;

import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Ground.Landing;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

/** Where a blow throws the player over a drop or into lava, and what that costs them, wherever they are on their path then. */
final class Falls {
	/** Vanilla: how fast a blow throws a player up who is on the ground ({@code LivingEntity.knockback}). */
	private static final double UP = 0.4;
	/** Vanilla: how fast a hoglin does besides on average, which is up to twice as fast ({@code HoglinBase.throwTarget}). */
	private static final double HOGLIN_UP = 0.25;

	/** How something throws a player. */
	private enum Throw {
		/**
		 * Vanilla: 0.4 blocks a tick to the side as well ({@code LivingEntity.dealDefaultKnockback}), which keeps them in the air for 11 ticks. Of that the
		 * ground takes all but 0.546 in the first tick, and the air all but 0.91 in each other one. Derived: {@code 0.4 * (1 + 0.546 * (1 - 0.91^10) / 0.09)}
		 * = 1.9 when they stand, and 4 when they go that way and do not let go of the keys. Design choice: between them. Cost: a drop 4 blocks away can still
		 * hurt.
		 */
		USUAL(3, UP),
		/**
		 * What a hoglin does comes to 2 blocks to a side on average and 4 at most. Design choice: between them, and on average up. Cost: every other time a
		 * fall is deeper than that, by up to 2.2 blocks.
		 */
		HOGLIN(3, UP + HOGLIN_UP),
		/** The same when a shield stops the blow itself. */
		HOGLIN_AT_SHIELD(3, HOGLIN_UP),
		/**
		 * Vanilla: its knockback of 1.5 adds 0.75 to a side ({@code Ravager.createAttributes}, {@code LivingEntity.causeExtraKnockback}) to the 0.2 that are
		 * left of the first 0.4. Derived as above: 4.5 when they stand, and 6.6 when they go that way. Design choice: between them. Cost: a drop 6 blocks away
		 * can still hurt.
		 */
		RAVAGER(5, UP),
		/**
		 * When a shield stops its blow ({@code Ravager.strongKnockback}), which throws them up by 0.2. Measured in 20 blows on a shield: 13 threw the player by
		 * 6.4 to 8.1 blocks. The others stunned it, and 49 ticks later it roared, which threw the player by 7.2 to 9.6. Design choice: not to reckon with the
		 * roar. Cost: whoever stays beside it near a drop until then can still be thrown over it. In simulated fights, up to 7 of 100 ended like that.
		 */
		RAVAGER_AT_SHIELD(8, 0.2);

		/** How many blocks to a side. */
		private final int far;
		/** How many blocks up, from where a fall begins. */
		private final double high;

		Throw(int far, double up) {
			this.far = far;
			high = Body.rise(up);
		}
	}

	/** Vanilla: how likely it does that and is not stunned ({@code Ravager.blockedByItem}). */
	private static final double OFTEN = 0.5;
	/** Design choice: in so many directions it is looked for. Cost: a gap that is narrower than a block at the end of the throw can be missed. */
	private static final int WAYS = 16;
	private static final double WAY = 360.0 / WAYS;
	/** In place of one of them: in any direction. */
	private static final int ANY = WAYS;

	private final Ground ground;
	private final Path path;
	/** Where the feet of the player are after each tick, also in the air. */
	private final Pos[] feet;
	private final double health;
	/** What is known already: for each tick and direction. A fight asks for it some thousand times in a tick. */
	private final Map<Throw, List<List<Landing>>> known = new EnumMap<>(Throw.class);

	/**
	 * @param place  where the player belongs in the grid now
	 * @param health what they have left, and the most that a fall can cost them
	 */
	Falls(Ground ground, Pos place, Path path, double health) {
		this.ground = ground;
		this.path = path;
		this.health = health;
		feet = new Pos[path.ticks() + 1];
		feet[0] = place;
		for (int t = 1; t < feet.length; t++) feet[t] = after(feet[t - 1], path.at(t));
	}

	private Pos after(Pos before, At at) {
		if (before.x() == (int) Math.floor(at.x()) && before.z() == (int) Math.floor(at.z())) return before;
		Pos feet = ground.onward(before, at.x(), at.z());
		return feet == null ? before : feet;
	}

	/** The health that they cost on average. */
	static double cost(List<Landing> falls) {
		double cost = 0;
		for (Landing fall : falls) cost += fall.likely() * fall.damage();
		return cost;
	}

	/** Where a blow in that tick throws the player that comes from there, when that hurts. */
	List<Landing> thrown(int tick, double toward) {
		return thrown(Throw.USUAL, tick, way(toward));
	}

	/** The same for the blow of a mob that throws them like that, when nothing stops it. */
	List<Landing> thrown(Hurl hurl, int tick, double toward) {
		return switch (hurl) {
			case AS_USUAL -> thrown(tick, toward);
			case ANYWHERE -> worse(thrown(Throw.HOGLIN, tick, way(toward)), thrown(Throw.HOGLIN, tick, ANY));
			case FAR -> thrown(Throw.RAVAGER, tick, way(toward));
		};
	}

	/** The same when a shield stops it. */
	List<Landing> behindShield(Hurl hurl, int tick, double toward) {
		return switch (hurl) {
			case AS_USUAL -> List.of();
			case ANYWHERE -> thrown(Throw.HOGLIN_AT_SHIELD, tick, ANY);
			case FAR -> thrown(Throw.RAVAGER_AT_SHIELD, tick, way(toward));
		};
	}

	/** How likely it throws them then. */
	static double often(Hurl hurl) {
		return hurl == Hurl.FAR ? OFTEN : 1;
	}

	private static int way(double toward) {
		return Math.floorMod(Math.round(toward / WAY), WAYS);
	}

	private static List<Landing> worse(List<Landing> one, List<Landing> other) {
		return cost(one) >= cost(other) ? one : other;
	}

	private List<Landing> thrown(Throw by, int tick, int way) {
		int at = Math.min(tick, path.ticks());
		List<List<Landing>> falls = known.computeIfAbsent(by, _ -> new ArrayList<>(Collections.nCopies(feet.length * (WAYS + 1), null)));
		int here = at * (WAYS + 1) + way;
		if (falls.get(here) == null) falls.set(here, way == ANY ? anywhere(by, at) : straight(by, at, way));
		return falls.get(here);
	}

	/** Each direction is as likely. */
	private List<Landing> anywhere(Throw by, int tick) {
		TreeMap<Double, Double> likely = new TreeMap<>();
		IntStream.range(0, WAYS).forEach(way -> thrown(by, tick, way).forEach(fall -> likely.merge(fall.damage(), fall.likely() / WAYS, Double::sum)));
		return likely.entrySet().stream().map(fall -> new Landing(fall.getValue(), fall.getKey())).toList();
	}

	/** Design choice: how far they get is not known, so what is worst on the way counts. Cost: they keep away from some drops over which they would fly. */
	private List<Landing> straight(Throw by, int tick, int way) {
		At at = path.at(tick);
		double toward = Math.toRadians(way * WAY);
		List<Landing> worst = List.of();
		for (List<Landing> falls : ground.whenThrown(feet[tick], at.x(), at.z(), Math.sin(toward), -Math.cos(toward), by.far, by.high)) {
			worst = worse(worst, falls.stream().map(fall -> new Landing(fall.likely(), Math.min(health, fall.damage()))).toList());
		}
		return worst;
	}
}
