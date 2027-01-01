package wayfarer.core.road;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.Place;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Which steps are possible from one place to a neighboring one: which blocks have to go, whether they may, and what that costs. The one
 * place that decides it, for the search and again before each block that is dug. What has to be placed is up to {@link Paving}.
 */
final class Digging {
	/**
	 * Derived: the ticks that each block takes besides breaking it. Vanilla waits 5 between two blocks
	 * ({@code MultiPlayerGameMode.destroyDelay}), and one more passes until the player sees that it is gone. Measured in the game: with
	 * an iron pickaxe, stone takes 14 ticks a block, of which 8 are for breaking it.
	 */
	private static final int NEXT_BLOCK = 6;
	/**
	 * The ticks until a block that comes down lies where it has to be dug again. Measured in the game: a block of gravel takes 9 ticks
	 * with an iron shovel, and 19 when more gravel comes down after it.
	 */
	private static final int COMING_DOWN = 10;
	/**
	 * Design choice: digging away a floor that somebody can stand on, or placing one in the room above it, counts for so many ticks
	 * more, so that a road does not cut through an earlier one, which nobody remembers, or leave holes beside the way. Measured
	 * outside the game on saved terrain. For digging, with an experiment: without this, none of 11 roads straight down could be walked
	 * back up; with it, all of them. For placing, with this class: without it, 8 of 223 roads could not be walked back; with it, 1.
	 * Cost: roads take 6 to 8% longer. It is no guarantee.
	 */
	private static final int FLOOR = 100;

	private final Ground ground;
	private final Set<Obstacle> obstacles = EnumSet.noneOf(Obstacle.class);
	private final Paving paving;
	/**
	 * The ticks for each {@link CaveIn.Result#quiet} block, as steps from all sides and heights ask for the same ones. Measured
	 * outside the game: a third of the blocks to read, and half the time.
	 */
	private final Map<Pos, Double> quiet = new HashMap<>();

	/** For one search, or one look: what is found out about a block is not read again. */
	Digging(Ground ground) {
		this.ground = ground;
		paving = new Paving(ground, obstacles);
	}

	/** Why steps asked for so far were not possible. */
	Set<Obstacle> obstacles() {
		return obstacles;
	}

	/**
	 * The possible steps from a place to the neighboring columns that are {@code allowed}, those that can also be walked back. The
	 * place itself may still have to be dug.
	 *
	 * @param paved whether the place gets its floor from the step that leads there
	 */
	List<Step> steps(Pos from, boolean paved, Predicate<Pos> allowed) {
		List<Step> steps = new ArrayList<>();
		Place start = paved ? paved(from) : place(from);
		if (start == null) return steps;
		Set<Pos> cleared = cleared(start);
		for (Pos side : from.beside()) {
			if (!allowed.test(side)) continue;
			if (ground.cell(side).kind() == Cell.Kind.UNLOADED) {
				obstacles.add(Obstacle.NOT_LOADED);
				continue;
			}
			for (int y = Moves.highest(start); y >= Math.floor(start.floor() - Body.JUMP_HEIGHT); y--) {
				Step step = step(start, cleared, side.up(y - side.y()));
				if (step != null) steps.add(step);
			}
		}
		return steps;
	}

	/** The one of these {@link #steps} that leads to {@code to}, or null if it is not possible. */
	Step step(Pos from, Pos to) {
		Place start = place(from);
		return start == null ? null : step(start, cleared(start), to);
	}

	/** See {@link KeptBlock#at}. */
	KeptBlock kept(Pos target) {
		Place place = place(target);
		if (place == null) place = paved(target);
		for (Pos pos : place.room(place.floor()).reversed()) {
			Material material = ground.material(pos);
			if (isOpen(pos) || ground.cell(pos).kind() == Cell.Kind.UNLOADED || material.fluid()) continue;
			Obstacle why = whyKept(material);
			if (why != null) return new KeptBlock(pos, why);
		}
		return null;
	}

	/** The blocks to place beside a place, see {@link Paving#sides}. */
	List<Pos> sides(Pos pos) {
		Place place = place(pos);
		return place == null ? List.of() : paving.sides(place);
	}

	private Step step(Place start, Set<Pos> cleared, Pos to) {
		Place end = place(to);
		List<Pos> floor = end == null ? paving.floor(start, to) : List.of();
		if (!floor.isEmpty()) end = paved(to);
		if (end == null) return null;
		double step = Moves.step(start, end);
		if (Double.isNaN(step) || Double.isNaN(Moves.step(end, start)) || !Moves.spares(ground, start, step)) return null;
		if (ground.breath().bar(start.pos(), to)) {
			obstacles.add(Obstacle.BREATH);
			return null;
		}
		// In this order, so that each block is in sight once those before it are gone.
		List<Pos> dig = Moves.room(start, end).stream().filter(pos -> !isOpen(pos) && !cleared.contains(pos)).toList();
		double ticks = dig.isEmpty() ? 0 : ticks(start, end, dig, new CaveIn(ground, cleared));
		if (Double.isNaN(ticks)) return null;
		List<Pos> sides = paving.sides(end);
		if (!floor.isEmpty() && floor.size() + sides.size() > ground.blocks()) {
			obstacles.add(Obstacle.NO_BLOCKS);
			return null;
		}
		for (Pos block : floor) {
			if (paving.fillsRoom(block)) ticks += FLOOR;
		}
		return new Step(start.pos(), to, dig, floor, sides, Moves.ticks(start, end, step), ticks);
	}

	/** The place with feet in {@code pos} once that is dug, or null without a floor. A partial block is a floor itself, and is kept. */
	private Place place(Pos pos) {
		Cell below = ground.cell(pos.down(1));
		Place now = Place.of(pos, ground.cell(pos), below);
		return now != null ? now : Place.of(pos, Cell.OPEN, below);
	}

	/** The same place once a full block is placed below it. */
	private static Place paved(Pos pos) {
		return Place.of(pos, Cell.OPEN, Cell.SOLID);
	}

	/**
	 * What is there now, but gone when the player stands in that place: the step that leads there digs the room for the body, and
	 * what is loose above comes down then.
	 */
	private Set<Pos> cleared(Place place) {
		CaveIn caveIn = new CaveIn(ground, Set.of());
		for (Pos pos : place.room(place.floor())) {
			if (!isOpen(pos)) caveIn.dig(pos);
		}
		return caveIn.gone();
	}

	private boolean isOpen(Pos pos) {
		return ground.cell(pos).kind() == Cell.Kind.OPEN;
	}

	/** The ticks to dig these blocks one after another, or NaN if one of them must stay or the floor does not. */
	private double ticks(Place from, Place to, List<Pos> dig, CaveIn caveIn) {
		double ticks = 0;
		for (Pos block : dig) {
			ticks += ticks(from, block, caveIn);
			if (Double.isNaN(ticks)) return ticks;
		}
		return caveIn.isLoose(to.pos().down(1)) ? mustStay(Obstacle.LOOSE) : ticks;
	}

	/** The ticks that one more block takes, or NaN if it must stay. */
	private double ticks(Place from, Pos block, CaveIn caveIn) {
		Double known = quiet.get(block);
		if (known != null) return known;
		CaveIn.Result after = caveIn.dig(block);
		double ticks = after.flows() ? mustStay(Obstacle.FLUID) : breaking(block);
		for (Pos loose : after.comesDown()) {
			// Above the player or under them.
			if (loose.sameColumn(from.pos())) ticks = mustStay(Obstacle.LOOSE);
			// It lies where the block was then, and has to be dug there.
			if (loose.sameColumn(block)) ticks += COMING_DOWN + breaking(loose);
		}
		if (ground.standable(ground.placeOn(block))) ticks += FLOOR;
		if (after.quiet()) quiet.put(block, ticks);
		return ticks;
	}

	/** The ticks to break the block and get to the next one, or NaN if a road must not or the player cannot break it. */
	private double breaking(Pos block) {
		Material material = ground.material(block);
		Obstacle why = whyKept(material);
		return why == null ? material.breakTicks() + NEXT_BLOCK : mustStay(why);
	}

	/** Why a road must not dig that block or the player cannot break it, or null. */
	private static Obstacle whyKept(Material material) {
		if (material.breakTicks() == Material.UNBREAKABLE) return Obstacle.UNBREAKABLE;
		return material.natural() ? null : Obstacle.NOT_NATURAL;
	}

	/** Remembers why, and answers NaN, which any sum with it is as well. */
	private double mustStay(Obstacle why) {
		obstacles.add(why);
		return Double.NaN;
	}
}
