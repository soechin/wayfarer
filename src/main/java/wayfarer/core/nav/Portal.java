package wayfarer.core.nav;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The nether portal that a player is in. */
final class Portal {
	private Portal() {
	}

	/**
	 * All blocks of the portal that a body with the feet there is in, none when it is in none. Vanilla: a portal is at most 21 blocks wide and 21 high
	 * ({@code PortalShape.MAX_WIDTH} and {@code MAX_HEIGHT}), so there are few to look at.
	 */
	static Set<Pos> around(Grid grid, Pos feet) {
		Set<Pos> portal = new HashSet<>();
		Deque<Pos> open = new ArrayDeque<>(List.of(feet, feet.up(1)));
		while (!open.isEmpty()) {
			Pos at = open.pop();
			if (grid.cell(at).kind() != Cell.Kind.PORTAL || !portal.add(at)) continue;
			open.addAll(at.beside());
			open.add(at.up(1));
			open.add(at.down(1));
		}
		return portal;
	}
}
