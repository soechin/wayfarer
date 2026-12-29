package wayfarer.client.nav;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Breath;
import wayfarer.client.world.DragonSight;
import wayfarer.core.attacking.DragonRules;
import wayfarer.core.attacking.Refuge;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder.Target;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Where the player is out of the reach of the ender dragon, as far as that is possible. Client thread only. */
public final class Shelter {
	private Shelter() {
	}

	/**
	 * Where to go, the best first: around the place where it lands, at the distance where they can wait for it, or anywhere out of its breath.
	 *
	 * @param within  how far away from there the player can be to go to that distance
	 * @param touches whether something else hurts who stands there
	 */
	public static List<Target> targets(LocalPlayer player, Grid grid, Breath breath, double within, Predicate<Pos> touches) {
		Predicate<Pos> willHurt = p -> breath.reaches(player, grid, p, true) || touches.test(p);
		Pos here = Walking.place(player, grid);
		List<Target> targets = new ArrayList<>();
		DragonSight dragon = DragonSight.of(player);
		if (dragon != null && dragon.away(player) <= within) {
			targets.add(Refuge.around(BlockSurroundings.pos(dragon.middle()), DragonRules.NEAREST, DragonRules.FARTHEST, _ -> true, willHurt));
		}
		targets.add(Refuge.around(here, 0, Double.POSITIVE_INFINITY, _ -> true, willHurt));
		targets.add(Refuge.around(here, 0, Double.POSITIVE_INFINITY, _ -> true, p -> breath.reaches(player, grid, p, false) || touches.test(p)));
		return targets;
	}
}
