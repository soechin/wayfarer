package wayfarer.core.road;

import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides the next small thing to do for a road that was found. It does not remember what was done: it looks at the world as it
 * is now, so gravel that has come down is dug like any other block.
 */
public final class RoadPlan {
	/**
	 * Design choice: how many steps of a road are used before the next search, which knows more of the world by then. Measured
	 * together with {@link RoadSearch#AHEAD}, which is three times as far, so that the road does not run into dead ends. Cost: more
	 * searches.
	 */
	static final int STEPS = 8;

	/** The next small thing to do. */
	public sealed interface Next {
		/** Break this block from where the player is. */
		record Dig(Pos block) implements Next {
		}

		/** Walk along these places, all of which can be walked to. */
		record Walk(List<Pos> route) implements Next {
		}

		/** Search again: the road is used up, or does not fit the world or the player any more. */
		record LookAgain() implements Next {
		}
	}

	private final List<Step> steps;

	/** @param road the steps that a {@link RoadSearch} has found */
	public RoadPlan(List<Step> road) {
		steps = List.copyOf(road.subList(0, Math.min(STEPS, road.size())));
	}

	/** The place on this road before {@code place}, or null; for the search that goes on from there. */
	public Pos before(Pos place) {
		return steps.stream().filter(step -> step.to().equals(place)).map(Step::from).findFirst().orElse(null);
	}

	/** What to do next for a player who is in the place {@code player}. */
	public Next next(Ground ground, Pos player) {
		Digging digging = new Digging(ground);
		List<Pos> route = new ArrayList<>();
		for (Step planned : steps) {
			// The steps before the one that begins at the player are done.
			if (route.isEmpty() && !planned.from().equals(player)) continue;
			Step now = digging.step(planned.from(), planned.to());
			if (now == null) return new Next.LookAgain();
			if (!now.dig().isEmpty()) return route.isEmpty() ? new Next.Dig(now.dig().getFirst()) : new Next.Walk(route);
			route.add(now.to());
		}
		return route.isEmpty() ? new Next.LookAgain() : new Next.Walk(route);
	}
}
