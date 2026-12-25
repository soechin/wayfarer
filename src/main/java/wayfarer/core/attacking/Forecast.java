package wayfarer.core.attacking;

import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * What hurts the player while they go along one path. The server is ahead of what the client shows by up to {@link Melee#UNSEEN} ticks, and each of
 * these is as likely, so there are as many courses that it can take.
 */
final class Forecast {
	/**
	 * Vanilla: a shield looks at where an arrow is, and that is where it has got into the body of the player ({@code AbstractArrow.stepMoveAndHit}, {@code
	 * LivingEntity.applyItemBlocking}). Derived: up to a right angle beside where it comes from, because the body is a square and it may come toward an edge.
	 */
	private static final double ARROW_WIDE = 90;

	private final Path path;
	private final Falls falls;
	private final Around around;
	private final List<List<Pursuit>> walks;
	/** Arrows and blasts, which come the same way whomever the player hits. */
	private final List<Blow> others;

	Forecast(Path path, Falls falls, Around around) {
		this.path = path;
		this.falls = falls;
		this.around = around;
		walks = around.mobs().stream().map(mob -> mob.walk(path)).toList();
		At now = path.now();
		Stream<Blow> blasts = around.blasts().stream().map(blast -> new Blow(blast.in() + 1, Blow.toward(blast.x() - now.x(), blast.z() - now.z()), 0,
			blast.cost(path.after()), 1, true));
		Stream<Blow> shots = around.dueShots().stream().map(shot -> {
			double toward = Blow.toward(shot.x() - now.x(), shot.z() - now.z());
			int tick = Math.max(1, shot.until(now));
			return new Blow(tick, toward, ARROW_WIDE, shot.damage() + falls.cost(tick, toward), shot.chance(path), true);
		});
		others = Stream.concat(blasts, shots).toList();
	}

	List<List<Pursuit>> walks() {
		return walks;
	}

	/** What may land, for each course and in the order in which it lands. */
	List<List<Blow>> courses(Hits hits) {
		return IntStream.rangeClosed(0, Melee.UNSEEN).mapToObj(age -> {
			List<Blow> blows = new ArrayList<>(others);
			for (int i = 0; i < walks.size(); i++) blows.addAll(around.mobs().get(i).blows(walks.get(i), path, falls, age, hits.landings()[i]));
			blows.sort(Blow.ORDER);
			return blows;
		}).toList();
	}

	/**
	 * @param danger  how much more of the body slides over a drop or into lava on that path
	 * @param stopped which part of each blow the shield stops
	 */
	Outlook outlook(double danger, Hits hits, ToDoubleFunction<Blow> stopped) {
		double[] losses = courses(hits).stream().mapToDouble(blows -> Blow.loss(blows, stopped, around.me().hurt())).toArray();
		double loss = 0;
		double dies = 0;
		for (double one : losses) {
			loss += one / losses.length;
			if (one >= around.me().health()) dies += 1.0 / losses.length;
		}
		double far = far(path.after().stream());
		boolean stays = around.goal() == null || far >= far(Stream.of(path.now()));
		int landing = hits.next(around.mobs());
		if (around.leaves()) return new Outlook(danger, dies, false, loss, 0, 0, room(hits), far);
		return new Outlook(danger, dies, around.presses() && landing == Hits.NEVER && stays, loss, hits.saved(), landing, room(hits), far);
	}

	private double room(Hits hits) {
		return IntStream.range(0, walks.size()).mapToDouble(i -> {
			Melee mob = around.mobs().get(i);
			return mob.room(walks.get(i), path, Math.min(path.ticks(), hits.landings()[i])) - mob.halfWindow();
		}).reduce(0, Math::min);
	}

	private double far(Stream<At> places) {
		Goal goal = around.goal();
		return goal == null ? 0 : places.mapToDouble(at -> Math.max(0, at.distance(goal.x(), goal.z()) - goal.within())).min().orElseThrow();
	}
}
