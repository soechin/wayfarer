package wayfarer.core.attacking;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Where a player behind a shield looks: to where most of what is about to hurt them comes from. */
final class Facing {
	/**
	 * Derived: the server learns in the next game tick where the player looks. Design choice: one more, because what is foreseen is not exact. Cost: of
	 * two blows from opposite sides that land 2 ticks after each other, only one is stopped.
	 */
	private static final int LATE = 2;
	/** Design choice: directions that differ by fewer degrees count as one, which saves time. Cost: the player looks that much beside the middle. */
	private static final double SAME = 2;

	private Facing() {
	}

	/**
	 * Where to look in each tick, from now on.
	 *
	 * @param courses what may happen, each as likely
	 * @param ticks   how far to look ahead
	 * @param yaw     where to look when nothing comes that a shield stops
	 */
	static double[] of(List<List<Blow>> courses, int ticks, double yaw) {
		List<Blow> blows = courses.stream().flatMap(List::stream).filter(blow -> blow.stops() && blow.expected() > 0).sorted(Blow.ORDER).toList();
		double[] faces = new double[ticks + 1];
		Arrays.fill(faces, yaw);
		if (blows.isEmpty()) return faces;
		List<Double> ways = ways(blows);
		double all = best(ways, blows);
		boolean covers = blows.stream().allMatch(blow -> blow.stopped(all) == 1);
		for (int t = 0; t <= ticks; t++) faces[t] = covers ? all : best(ways, next(blows, t));
		return faces;
	}

	/** Those that land soon after that tick, or else the next ones after it, or else all. */
	private static List<Blow> next(List<Blow> blows, int tick) {
		int first = blows.stream().mapToInt(Blow::tick).filter(at -> at >= tick).findFirst().orElse(0);
		int last = Math.max(first, tick + LATE);
		return blows.stream().filter(blow -> blow.tick() >= first && blow.tick() <= last).toList();
	}

	/** Where the most health is saved, and of two ways that are as good, the one that has it more in the middle. */
	private static double best(List<Double> ways, List<Blow> blows) {
		return ways.stream().max(Comparator.comparingDouble((Double way) -> blows.stream().mapToDouble(blow -> blow.expected() * blow.stopped(way)).sum())
			.thenComparingDouble(way -> -blows.stream().mapToDouble(blow -> blow.expected() * Math.abs(Blow.turn(way, blow.toward()))).sum())).orElseThrow();
	}

	/** To each of them, and to the middle between each two. */
	private static List<Double> ways(List<Blow> blows) {
		List<Double> to = new ArrayList<>();
		for (Blow blow : blows) if (to.stream().noneMatch(other -> Math.abs(Blow.turn(other, blow.toward())) < SAME)) to.add(blow.toward());
		List<Double> ways = new ArrayList<>(to);
		for (int i = 0; i < to.size(); i++) for (int j = 0; j < i; j++) ways.add(to.get(i) + Blow.turn(to.get(i), to.get(j)) / 2);
		return ways;
	}
}
