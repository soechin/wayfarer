package wayfarer.core.road;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Decides the next small thing to do for a road that was found. It does not remember what was done: it looks at the world as it
 * is now, so gravel that has come down is dug like any other block.
 */
public final class RoadPlan {
	/**
	 * Design choice: how many steps of a road are used before the next search, which knows more of the world by then; more on a
	 * detour, but no more in one walk. Measured together with {@link RoadSearch#AHEAD}, which is three times as far, so that the road
	 * does not run into dead ends. Cost: more searches.
	 */
	static final int STEPS = 8;

	/** The next small thing to do. */
	public sealed interface Next {
		/** Break this block from where the player is. */
		record Dig(Pos block) implements Next {
		}

		/** Place a block there from where the player is. */
		record Place(Pos block) implements Next {
		}

		/** Walk along these places, all of which can be walked to. */
		record Walk(List<Pos> route) implements Next {
		}

		/** Search again: the road is used up, or does not fit the world or the player any more. */
		record LookAgain() implements Next {
		}
	}

	/**
	 * What is left of the road in the world as it is now.
	 *
	 * @param dig   the blocks to dig, each once
	 * @param place the places that get a block, each once
	 * @param route the next places that can be walked to without either
	 */
	public record Left(List<Pos> dig, List<Pos> place, List<Pos> route) {
	}

	private final List<Step> steps;

	/**
	 * Uses more than {@link #STEPS} on a detour, until the road is nearer to the target than the player has been: a search from the
	 * middle of it can find another way that leads back, and so on in circles.
	 *
	 * @param road the steps that a {@link RoadSearch} has found
	 * @param trip where that search was for
	 */
	public RoadPlan(List<Step> road, Trip trip) {
		int used = Math.min(STEPS, road.size());
		while (used < road.size() && trip.left(road.get(used - 1).to()) >= trip.closest()) used++;
		steps = List.copyOf(road.subList(0, used));
	}

	/** The place on this road before {@code place}, or null; for the search that goes on from there. */
	public Pos before(Pos place) {
		return steps.stream().filter(step -> step.to().equals(place)).map(Step::from).findFirst().orElse(null);
	}

	/** What is left for a player who is in the place {@code player}, to show it to whoever watches. It does not decide anything. */
	public Left left(Ground ground, Pos player) {
		int reached = 0;
		while (reached < steps.size() && !steps.get(reached).from().equals(player)) reached++;
		// The step before can still need its sides. Beside the road and at its end all steps count: what is done is left out below.
		int first = reached == steps.size() ? 0 : Math.max(0, reached - 1);
		// The block beside one floor can be the next floor.
		Set<Pos> dig = new LinkedHashSet<>();
		Set<Pos> place = new LinkedHashSet<>();
		List<Pos> route = new ArrayList<>();
		for (int i = first; i < steps.size(); i++) {
			Step step = steps.get(i);
			step.dig().stream().filter(block -> ground.cell(block).kind() != Cell.Kind.OPEN).forEach(dig::add);
			step.floor().stream().filter(block -> ground.cell(block).top() != 1).forEach(place::add);
			if (i >= reached && dig.isEmpty() && place.isEmpty()) route.add(step.to());
			// The road goes on without those that cannot be placed any more, see Paving.sides.
			if (ground.blocks() > 0) step.sides().stream().filter(side -> ground.material(side).free()).forEach(place::add);
		}
		return new Left(List.copyOf(dig), List.copyOf(place), route);
	}

	/** What to do next for a player who is in the place {@code player}. */
	public Next next(Ground ground, Pos player) {
		Digging digging = new Digging(ground);
		if (!leadsThrough(player)) return backOn(digging, player);
		List<Pos> sides = new ArrayList<>(digging.sides(player));
		// Whoever leans out for one ends up on it, and if the call is over by then, nobody places the others.
		sides.sort(Comparator.comparing(side -> needsLeaningOut(ground, player, side)));
		List<Pos> route = new ArrayList<>();
		for (Step planned : steps) {
			// The steps before the one that begins at the player are done.
			if (route.isEmpty() && !planned.from().equals(player)) continue;
			Step now = digging.step(planned.from(), planned.to());
			if (now == null) return new Next.LookAgain();
			if (route.isEmpty()) {
				// The floor ahead comes last: whoever leans out to place it ends up on it.
				sides.removeAll(now.floor());
				if (!sides.isEmpty()) return place(ground, player, sides.getFirst());
				if (!now.dig().isEmpty()) return new Next.Dig(now.dig().getFirst());
				if (now.paves()) return place(ground, player, now.floor().getFirst());
			}
			if (!now.dig().isEmpty() || now.paves()) return new Next.Walk(route);
			route.add(now.to());
			if (!now.sides().isEmpty() || route.size() == STEPS) return new Next.Walk(route);
		}
		if (!route.isEmpty()) return new Next.Walk(route);
		return sides.isEmpty() ? new Next.LookAgain() : place(ground, player, sides.getFirst());
	}

	/** Whether there is no block to place this one against but the one that the player stands on, whose sides they do not see. */
	private static boolean needsLeaningOut(Ground ground, Pos player, Pos side) {
		return Stream.concat(Stream.of(side.down(1)), side.beside().stream()).noneMatch(at -> !at.sameColumn(player) && ground.cell(at).top() == 1);
	}

	/**
	 * To place the block, or first to dig a plant that can hide where to click for it, such as hanging vines: one where the player
	 * stands, or where they lean out to.
	 */
	private static Next place(Ground ground, Pos player, Pos block) {
		Pos beyond = block.up(player.y() - block.y());
		for (Pos pos : List.of(player.up(1), player, beyond.up(1), beyond)) {
			// What is in the place itself is replaced.
			if (!pos.equals(block) && ground.isPlant(pos) && ground.material(pos).breakTicks() != Material.UNBREAKABLE) return new Next.Dig(pos);
		}
		return new Next.Place(block);
	}

	private boolean leadsThrough(Pos place) {
		return steps.stream().anyMatch(step -> step.from().equals(place) || step.to().equals(place));
	}

	/**
	 * Back to the first place of the road that a player beside it can just walk to: whoever leans out over the edge to place a block
	 * ends up on it.
	 */
	private Next backOn(Digging digging, Pos player) {
		for (Step step : steps) {
			for (Pos place : List.of(step.from(), step.to())) {
				Step back = player.stepsToColumn(place) == 1 ? digging.step(player, place) : null;
				if (back != null && back.dig().isEmpty() && !back.paves()) return new Next.Walk(List.of(place));
			}
		}
		return new Next.LookAgain();
	}
}
