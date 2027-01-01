package wayfarer.core.nav;

import java.util.HashMap;
import java.util.Map;

/**
 * What a player remembers of a world of which only the surroundings are loaded. Whoever has come over a long bridge still knows where it begins once that is out
 * of sight, and so that it leads to land. Of what they have never seen they know nothing. Cost: what somebody changes there meanwhile they find out only when they see it.
 */
public final class LastSeen {
	private final Map<Pos, Cell> seen = new HashMap<>();

	/** That world as it is now, and where it is not loaded as it was when somebody looked at it there through this. */
	public Grid in(Grid world) {
		return world.with((x, y, z) -> {
			Cell cell = world.cell(x, y, z);
			Pos pos = new Pos(x, y, z);
			if (cell.kind() == Cell.Kind.UNLOADED) return seen.getOrDefault(pos, cell);
			seen.put(pos, cell);
			return cell;
		});
	}
}
