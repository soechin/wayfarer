package wayfarer.core.attacking;

import wayfarer.core.attacking.Blow.Toll;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;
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
	/** Arrows and the falls of the player themselves, which come the same way whomever they hit. */
	private final List<Blow> sure;

	Forecast(Path path, Falls falls, Around around) {
		this.path = path;
		this.falls = falls;
		this.around = around;
		walks = around.mobs().stream().map(mob -> mob.walk(path)).toList();
		At now = path.now();
		Stream<Blow> shots = around.dueShots().stream().map(shot -> {
			double toward = Blow.toward(shot.x() - now.x(), shot.z() - now.z());
			int tick = Math.max(1, shot.until(now));
			return new Blow(tick, toward, ARROW_WIDE, shot.damage(), falls.thrown(tick, toward), shot.chance(path), true);
		});
		sure = Stream.concat(shots, path.fell().stream().map(fall -> new Blow(fall.tick(), 0, 0, Math.min(fall.damage(), around.me().health()), List.of(), 1, false))).toList();
	}

	Path path() {
		return path;
	}

	List<List<Pursuit>> walks() {
		return walks;
	}

	/** What may land, for each course and in the order in which it lands. */
	List<List<Blow>> courses(Hits hits) {
		return IntStream.rangeClosed(0, Melee.UNSEEN).mapToObj(age -> {
			List<Blow> blows = new ArrayList<>(sure);
			for (int i = 0; i < walks.size(); i++) blows.addAll(around.mobs().get(i).blows(course(i, hits, age), path, falls, hits.landings()[i], hits.kills()[i]));
			around.blasts().forEach(blast -> blows.addAll(blast(blast, hits, age)));
			blows.sort(Blow.ORDER);
			return blows;
		}).toList();
	}

	private List<Pursuit> course(int mob, Hits hits, int age) {
		return around.mobs().get(mob).course(walks.get(mob), path, age, hits.landings()[mob]);
	}

	private List<Blow> blast(Blast blast, Hits hits, int age) {
		return blast.blows(path, course(blast.mob(), hits, age), hits.dead(blast.mob()));
	}

	/**
	 * @param danger  how much more of the body slides into lava, water or a drop without a floor on that path
	 * @param stopped which part of each blow the shield stops
	 */
	Outlook outlook(double danger, Hits hits, ToDoubleFunction<Blow> stopped) {
		List<Toll> tolls = courses(hits).stream().map(blows -> Blow.toll(blows, stopped, around.me().hurt(), around.me().health())).toList();
		double loss = tolls.stream().mapToDouble(Toll::loss).average().orElseThrow();
		double dies = tolls.stream().mapToDouble(Toll::dies).average().orElseThrow();
		double far = far(path.after().stream());
		if (around.leaves()) return new Outlook(danger, dies, 0, loss, 0, 0, room(hits), far);
		boolean stays = around.goal() == null || far >= far(Stream.of(path.now()));
		// Design choice: to let a creeper explode is not worth any hit, also when it does not hurt, because it takes the blocks with it. Cost: the player
		// gets away from it although they could hit another mob meanwhile.
		boolean explodes = around.blasts().stream().anyMatch(blast -> !blast(blast, hits, 0).isEmpty());
		int landing = explodes ? Hits.NEVER : hits.next(around.mobs());
		double late = landing <= around.within() + Melee.UNTIL_HIT ? 0 : stays ? Double.POSITIVE_INFINITY : far;
		return new Outlook(danger, dies, late, loss, hits.saved(), landing, room(hits), far);
	}

	private double room(Hits hits) {
		DoubleStream mobs = IntStream.range(0, walks.size()).mapToDouble(i -> {
			Melee mob = around.mobs().get(i);
			return mob.room(walks.get(i), path, Math.min(path.ticks(), hits.landings()[i])) - mob.halfWindow();
		});
		DoubleStream blasts = around.blasts().stream().filter(blast -> hits.dead(blast.mob()) >= blast.in())
			.mapToDouble(blast -> blast.room(path, course(blast.mob(), hits, 0)));
		return DoubleStream.concat(mobs, blasts).reduce(0, Math::min);
	}

	private double far(Stream<At> places) {
		Goal goal = around.goal();
		return goal == null ? 0 : places.mapToDouble(at -> Math.max(0, at.distance(goal.x(), goal.z()) - goal.within())).min().orElseThrow();
	}
}
