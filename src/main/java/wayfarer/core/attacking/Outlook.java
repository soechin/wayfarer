package wayfarer.core.attacking;

import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Step;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * What comes of it when the player goes on in one way for a while. The best outlook comes first. What is compared later matters only when all before it
 * is equal, so nothing has to be weighed against something else.
 *
 * @param danger  how much more of the body slides over a drop or into lava
 * @param evades  whether the player only avoids mobs and hits none, although nothing ends that but a hit. Arrows and blasts are over by themselves.
 * @param loss    the health that it likely costs
 * @param landing in how many ticks the player's next hit lands
 * @param room    how far the nearest mob stays out of its reach of the player, up to half of how much farther the player reaches
 * @param far     how near the player gets to where they want to be, because they can let go of the keys there
 */
record Outlook(double danger, boolean evades, double loss, int landing, double room, double far) implements Comparable<Outlook> {
	/** Rounding must not make a way better than another one. */
	private static final double EPSILON = 1e-6;
	private static final Comparator<Outlook> ORDER = Comparator.comparingLong((Outlook one) -> rounded(one.danger)).thenComparing(Outlook::evades)
		.thenComparingLong(one -> rounded(one.loss)).thenComparingInt(Outlook::landing).thenComparingLong(one -> -rounded(one.room))
		.thenComparingLong(one -> rounded(one.far));

	/** @param yaw where the player looks when they do not turn away for the step, so that they can hit */
	static Outlook of(double danger, Path path, double yaw, Step step, Around around) {
		List<Melee> mobs = around.mobs();
		List<List<Pursuit>> walks = mobs.stream().map(mob -> mob.walk(path)).toList();
		int[] landings = landings(path, mobs, walks, step.yaw() == yaw);
		int first = Arrays.stream(landings).min().orElse(path.ticks());
		int guard = step.stands() ? around.guard() : Footwork.UNGUARDED;
		List<Shot> shots = around.dueShots();
		double loss = around.blasts().stream().filter(blast -> guard > blast.in() || !faces(path, yaw, blast.x(), blast.z())).mapToDouble(blast -> blast.cost(path.after())).sum()
			+ shots.stream().filter(shot -> guard > shot.until(path.now()) || !faces(path, yaw, shot.x(), shot.z())).mapToDouble(shot -> shot.cost(path.after())).sum();
		double room = 0;
		for (int i = 0; i < mobs.size(); i++) {
			Melee mob = mobs.get(i);
			List<Pursuit> walk = walks.get(i);
			boolean guarded = guard <= path.ticks() && faces(path, yaw, mob.at().x(), mob.at().z());
			loss += mob.damage() * (guarded ? mob.chanceBefore(walk, path, guard) : mob.chance(walk, path, landings[i]));
			room = Math.min(room, mob.room(walk, path, landings[i], Melee.UNSEEN) - mob.halfWindow());
		}
		Goal goal = around.goal();
		return new Outlook(danger, first == path.ticks() && !around.leaves() && around.blasts().isEmpty() && shots.isEmpty(), loss, around.leaves() ? 0 : first, room,
			goal == null ? 0 : path.after().stream().mapToDouble(at -> Math.max(0, at.distance(goal.x(), goal.z()) - goal.within())).min().orElseThrow());
	}

	/** Vanilla: a shield blocks all that comes from the half in front of the player ({@code BlocksAttacks.DamageReduction.horizontalBlockingAngle}). */
	private static boolean faces(Path path, double yaw, double x, double z) {
		double toward = Math.toRadians(yaw);
		return (z - path.now().z()) * Math.cos(toward) - (x - path.now().x()) * Math.sin(toward) > 0;
	}

	/** When the next hit on each mob lands: the player hits one in a tick, each as soon as that counts, and the nearest one first. */
	private static int[] landings(Path path, List<Melee> mobs, List<List<Pursuit>> walks, boolean hits) {
		int[] landings = new int[mobs.size()];
		Arrays.fill(landings, path.ticks());
		for (int t = 1; hits && t + Melee.UNTIL_HIT < path.ticks(); t++) {
			int now = t;
			IntStream.range(0, landings.length).filter(i -> landings[i] == path.ticks() && mobs.get(i).recovering() <= now
					&& mobs.get(i).isInReach(walks.get(i).get(now), path.at(now - 1)))
				.boxed().min(Comparator.comparing(i -> path.at(now - 1).distance(walks.get(i).get(now).x(), walks.get(i).get(now).z())))
				.ifPresent(i -> landings[i] = now + Melee.UNTIL_HIT);
		}
		return landings;
	}

	private static long rounded(double value) {
		return Math.round(value / EPSILON);
	}

	@Override
	public int compareTo(Outlook other) {
		return ORDER.compare(this, other);
	}
}
