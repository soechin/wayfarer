package wayfarer.core.attacking;

import wayfarer.core.attacking.Footwork.Around;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * When the player hits which mob while they go along a path, each once at most.
 *
 * @param first    the index of the mob that they hit right now, or {@link #NOBODY}
 * @param landings when the hit on each of them lands, or {@link #NEVER}
 * @param kills    whether that kills it. Of a hit that was sent already this is not known.
 * @param saved    the health that all of them save in the rest of the fight
 */
record Hits(int first, int[] landings, boolean[] kills, double saved) {
	static final int NOBODY = -1;
	/** Later than any path goes. */
	static final int NEVER = 1000;

	/** The player only holds out. */
	static Hits none(List<Melee> mobs) {
		return new Hits(NOBODY, sent(mobs), new boolean[mobs.size()], 0);
	}

	/** One hit, on that mob in that many ticks. */
	static Hits one(Around around, int mob, int tick) {
		int[] landings = sent(around.mobs());
		boolean[] kills = new boolean[landings.length];
		double strength = around.me().charge().after(tick);
		landings[mob] = tick + Melee.UNTIL_HIT;
		kills[mob] = kills(around.mobs().get(mob), strength);
		return new Hits(tick == 0 ? mob : NOBODY, landings, kills, around.mobs().get(mob).worth() * strength);
	}

	/** Whether a hit of that strength, as a part of one that comes as soon as it counts, kills it. */
	private static boolean kills(Melee mob, double strength) {
		return mob.foe().hits() <= 1 && strength >= 1;
	}

	/** Each as soon as that counts, one in a tick and the nearest one first. */
	static Hits soon(Around around, Path path, List<List<Pursuit>> walks) {
		List<Melee> mobs = around.mobs();
		int[] landings = sent(mobs);
		boolean[] kills = new boolean[landings.length];
		int first = NOBODY;
		int last = NOBODY;
		double saved = 0;
		for (int t = around.me().ready(); t + Melee.UNTIL_HIT <= path.ticks(); t++) {
			int now = t;
			int mob = IntStream.range(0, landings.length).filter(i -> landings[i] == NEVER && canHit(mobs.get(i), walks.get(i), path, now)).boxed()
				.min(Comparator.comparing(i -> path.at(now).distance(walks.get(i).get(now).x(), walks.get(i).get(now).z()))).orElse(NOBODY);
			if (mob == NOBODY) continue;
			double strength = last == NOBODY ? around.me().charge().after(t) : around.me().charge().between(t - last);
			landings[mob] = t + Melee.UNTIL_HIT;
			kills[mob] = kills(mobs.get(mob), strength);
			saved += mobs.get(mob).worth() * strength;
			last = t;
			if (t == 0) first = mob;
		}
		return new Hits(first, landings, kills, saved);
	}

	/**
	 * Whether the player could hit it in that tick of the path. Design choice: whether a block is in between is looked up for where it is now. Cost: of one that
	 * comes around a corner that is only foreseen once they see it.
	 */
	static boolean canHit(Melee mob, List<Pursuit> walk, Path path, int tick) {
		return mob.recovering() <= tick && mob.sent() == Melee.NOT_SENT && mob.isInReach(walk.get(tick), path, tick)
			&& (tick == 0 ? mob.open() : mob.sight().isOpen(path.at(tick), path.higher(tick)));
	}

	private static int[] sent(List<Melee> mobs) {
		return mobs.stream().mapToInt(mob -> mob.sent() == Melee.NOT_SENT ? NEVER : mob.sent()).toArray();
	}

	/** When the first of them lands that was not sent before. */
	int next(List<Melee> mobs) {
		return IntStream.range(0, landings.length).filter(i -> mobs.get(i).sent() == Melee.NOT_SENT).map(i -> landings[i]).min().orElse(NEVER);
	}

	/** When that mob is dead, or {@link #NEVER}. */
	int dead(int mob) {
		return kills[mob] ? landings[mob] : NEVER;
	}
}
