package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.function.Predicate;

/**
 * How the player gets at the work: over the ground, up on helper blocks and down again, which they take away when nobody needs them any more. Each of
 * these is one of the {@link SmallThings}. Client thread only.
 */
final class Moving {
	private final LocalPlayer player;
	private final SmallThings doing;
	private final Helpers helpers;
	private final Stands stands;
	private final WorkProgress progress;
	/** Whether something was done since the player has stepped up on their last helper block. */
	private boolean useful;

	Moving(LocalPlayer player, SmallThings doing, Helpers helpers, Stands stands, WorkProgress progress) {
		this.player = player;
		this.doing = doing;
		this.helpers = helpers;
		this.stands = stands;
		this.progress = progress;
	}

	/** Takes note that something is done, so that it can look different from everywhere. */
	void worked() {
		progress.worked();
		stands.worked();
		useful = true;
	}

	/** Goes to the best place for these tasks, or steps up on a helper block there; answers whether there is one. The arguments are those of {@link Stands#next}. */
	boolean go(Look look, Reachable tasks, Stage stage, Stands.May may, boolean arrived) {
		boolean here = PlayerMotion.of(player).isInside(look.place);
		if (here) stands.isBare(look.place, stage);
		Stands.Stand stand = stands.next(look, tasks, stage, may, arrived);
		if (stand == null) return false;
		if (!stand.way().isEmpty() || !here) walk(stand.grid(), look.place, stand.way());
		else if (stand.higher() > 0) raise(look.place);
		return true;
	}

	/**
	 * Goes one block up on the pillar on which the player stands, or down.
	 *
	 * @param higher whether it helps to go up
	 * @param stage  to which stage the tasks belong for which that was looked at
	 */
	void climb(Look look, boolean higher, Stage stage) {
		if (higher) {
			raise(look.place);
			return;
		}
		if (!isUpright()) return;
		if (!useful) stands.wasted(look.place);
		stands.isBare(look.place, stage);
		useful = true;
		doing.begin(helpers.lower(), result -> {
			if (result.ok()) {
				helpers.lowered();
			} else {
				progress.failed(look.place);
				helpers.fallen();
			}
		});
	}

	private void raise(Pos place) {
		useful = false;
		doing.begin(helpers.place(place, null), result -> {
			if (result.ok()) {
				helpers.raised(place);
				return;
			}
			stands.noPillar(place);
			progress.failed(place);
		});
	}

	/** Whether the player stands, and not still bent down from placing a block, when they do not reach as far. */
	private boolean isUpright() {
		return player.getPose() == Pose.STANDING;
	}

	/**
	 * Begins to take away a helper block that is in reach and no longer needed; answers whether there is one.
	 *
	 * @param isNeeded whether there is still something to do in the place that one was for
	 */
	boolean clearHere(Look look, Predicate<Pos> isNeeded) {
		Pos block = helpers.toClear(look.place, isNeeded);
		if (block == null) return false;
		if (!isUpright()) return true;
		doing.begin(Breaking.ready(player, BlockSurroundings.at(block), false), result -> {
			if (result.ok()) helpers.cleared(block);
			else helpers.giveUp(block);
		});
		return true;
	}

	/** The same for one that is farther away. */
	boolean clear(Look look, Predicate<Pos> isNeeded) {
		List<Pos> way = helpers.wayToClear(look.grid, look.place, PlayerMotion.of(player).isInside(look.place), isNeeded);
		if (way == null) return false;
		walk(look.grid, look.place, way);
		return true;
	}

	/** Begins to walk along these places, or with none only to the middle of {@code place}, where the player is. */
	void walk(Grid grid, Pos place, List<Pos> steps) {
		Pos end = steps.isEmpty() ? place : steps.getLast();
		doing.begin(Ready.to(Walking.along(player, grid, Goal.at(end), place, steps, true)), result -> {
			if (!result.ok()) progress.failed(place);
		});
	}
}
