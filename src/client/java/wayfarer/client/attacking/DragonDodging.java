package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import wayfarer.client.attacking.DragonPassing.Passing;
import wayfarer.client.control.Action;
import wayfarer.client.control.Action.Interruption;
import wayfarer.client.control.Aside;
import wayfarer.client.control.UseKey;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.Breath;
import wayfarer.client.world.Health;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.Refuge;
import wayfarer.core.attacking.Sweep;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.PartWay;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Danger;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.nav.Way.Spot;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Lets the player get out of the way of the ender dragon, whatever they are doing, and come back when it has flown past. Where they do not get away in time, they go to
 * where it hits them less often, and raise their shield only when they would die otherwise, because it wears off fast. Measured on hard in iron armor with 230 charges
 * from the middle of the end at a player 20 to 48 blocks away who has a bucket of water for the fall: with the shield raised for each one that touched them, a charge
 * took 99 of the 336 that it lasts on average and 0.3 health. Like this it takes 1 and 6 health, 14.6 at most, and 57 instead of 38 did nothing at all, because they do
 * not stop for the shield. Nobody died. Cost: without that bucket, 6 died instead of 2, by the fall. Client thread only.
 */
public final class DragonDodging implements Aside {
	/** Design choice: enough for all places within 20 blocks, and to get out of 7 charges took 7 to 20. Cost: they do not find one behind a longer way around. */
	private static final int MOST_PLACES = 2000;
	/** Design choice: how long to wait after a search that has found nothing, because it is the longest one. Cost: they find a way so much later. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND / 2;

	private final Attackers attackers;
	private final DragonPassing dragons = new DragonPassing();
	/** Null while no dragon is in the way of the player. It knows the player and with them their whole world, so none is kept longer. */
	private Moves moves;
	private int untilLook;

	public DragonDodging(Attackers attackers) {
		this.attackers = attackers;
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) moves = null;
		});
	}

	@Override
	public Taken takes(LocalPlayer player, Action during) {
		List<Passing> passing = dragons.next(player);
		if (moves != null && moves.player != player) moves = null;
		if (untilLook > 0) untilLook--;
		if (moves == null && passing.isEmpty() || !isPossible(player)) {
			moves = null;
			return Taken.NO;
		}
		if (moves == null) moves = new Moves(player);
		Taken taken = moves.next(passing, during);
		if (taken == Taken.NO) moves = null;
		return taken;
	}

	/**
	 * Whoever jumps over a gap has to get to the other side, and whoever is in lava out of it. Vanilla: no shield stops the breath of the dragon, so whoever is in that
	 * gets out of it instead.
	 */
	private boolean isPossible(LocalPlayer player) {
		boolean flies = PlayerMotion.inTheAir(player) && (moves == null || moves.walk == null);
		return !flies && !player.isSpectator() && !player.getAbilities().invulnerable && !player.isSleeping() && !player.isInLava() && !Breath.hurts(player);
	}

	/** Nothing for the way back, and nothing for a player who waits for it without having moved. */
	@Override
	public Phrase quickMove() {
		if (moves.guards) return HudText.RAISING_SHIELD.of();
		return moves.returns ? null : HudText.DODGING_DRAGON.of();
	}

	@Override
	public ClientInput input() {
		return moves.walk.input();
	}

	/** From when a dragon is about to touch the player until they are back. */
	private final class Moves {
		private final LocalPlayer player;
		private final Grid grid;
		/** Where they were. */
		private final Pos from;
		/** Whether they have left that place, or wait there. */
		private boolean away;
		private Action walk;
		/** Whether that walk leads back. */
		private boolean returns;
		/** Whether they stay where they are, behind their shield, until it is away. */
		private boolean guards;

		Moves(LocalPlayer player) {
			this.player = player;
			grid = Walking.around(player);
			from = Walking.place(player, grid);
		}

		Taken next(List<Passing> passing, Action during) {
			List<Spot> way = ahead(away ? walk : during);
			boolean fast = away ? runs() : player.isSprinting();
			Passing first = passing.stream().min(Comparator.comparingInt(one -> touches(one, way, fast))).orElse(null);
			int touched = first == null ? Sweep.NEVER : touches(first, way, fast);
			guards &= !isAway(passing, List.of(here()));
			boolean needsShield = first != null && Shield.isReady(player) && (guards || needsShield(first));
			boolean getsAway = !guards && touched != Sweep.NEVER && getsAway(passing, way, fast, needsShield);
			guards = needsShield && (guards || !getsAway && touched <= Sweep.SHIELD);
			if (guards) {
				walk = null;
				new Shield(player).raise();
				player.lookAt(EntityAnchorArgument.Anchor.EYES, first.from());
				return Taken.STANDING;
			}
			if (touched == Sweep.NEVER) return away ? goesOn(passing, during) : Taken.NO;
			return getsAway || walk != null ? walks() : away ? Taken.STANDING : Taken.NO;
		}

		/**
		 * Whether it would kill them when it flies through them, or can throw them down where that does. Cost: its wings throw them away from it, which is not reckoned
		 * with here. So they also raise it where the drop is on its side, and not where it is two blocks away on the other.
		 */
		private boolean needsShield(Passing dragon) {
			Grid now = Walking.around(player);
			return Health.left(player) <= MobFacts.charge(player, dragon.dragon()) || Danger.isDeadly(now, Walking.place(player, now));
		}

		private Spot here() {
			return new Spot(player.getX(), player.getY(), player.getZ());
		}

		/** Whether none of them gets to one of these places from now on. */
		private static boolean isAway(List<Passing> passing, List<Spot> places) {
			return passing.stream().allMatch(one -> one.sweep().isAwayFrom(places));
		}

		private int touches(Passing dragon, List<Spot> way, boolean sprints) {
			return dragon.sweep().touches(here(), way, sprints);
		}

		private int hits(List<Passing> passing, List<Spot> way, boolean sprints, boolean stops) {
			return passing.stream().mapToInt(one -> one.sweep().hits(here(), way, sprints, stops)).sum();
		}

		private boolean runs() {
			return player.getFoodData().hasEnoughFood();
		}

		/** Where that leads. Cost: what they stop for on the way, such as a block to dig, is left out, so that they get out of the way later. */
		private static List<Spot> ahead(Action doing) {
			Way way = doing == null ? null : doing.way();
			return way == null ? List.of() : way.ahead().stream().skip(1).toList();
		}

		/**
		 * Begins to go to the nearest place where it does not get to them, which can be the one where they are; answers whether there is one. Without one, they go where
		 * it hits them less often than on the way on which they are.
		 */
		private boolean getsAway(List<Passing> passing, List<Spot> otherwise, boolean fast, boolean stops) {
			if (untilLook > 0) return false;
			Grid now = Walking.around(player);
			Pos place = Walking.place(player, now);
			ToDoubleFunction<Pos> harm = p -> p.equals(place) || PartWay.mayStop(now, p) && !Danger.isDeadly(now, p) ? hits(passing, List.of(Spot.of(now, p)), runs(), stops)
				: Double.POSITIVE_INFINITY;
			Refuge.Safest safest = new Refuge.Safest(harm);
			if (!player.isPassenger()) {
				PathFinder.Result way = PathFinder.search(now, place, safest, MOST_PLACES);
				if (way.found()) {
					goes(now, place, way.steps(), false);
					return true;
				}
			}
			untilLook = BETWEEN_LOOKS;
			if (safest.least() < hits(passing, otherwise, fast, stops)) {
				PathFinder.Result way = PathFinder.search(now, place, Goal.at(safest.best()), MOST_PLACES);
				if (way.found()) goes(now, place, way.steps(), false);
			}
			return false;
		}

		private void goes(Grid now, Pos place, List<Pos> steps, boolean back) {
			away = true;
			returns = back;
			walk = steps.isEmpty() ? null : Walking.running(player, now, Goal.at(steps.getLast()), place, steps);
			// Vanilla: whoever uses an item is slow.
			if (player.isUsingItem()) ((UseKey) Minecraft.getInstance()).wayfarer$letGo();
		}

		private Taken walks() {
			if (walk == null) return Taken.STANDING;
			ToolResult ended = walk.tick();
			if (ended == null) return Taken.MOVING;
			walk = null;
			// Whoever does not get back goes on from there.
			return returns && !ended.ok() ? Taken.NO : Taken.STANDING;
		}

		/** The dragon does not get to them. Whoever is attacked by something else while they wait fights that. */
		private Taken goesOn(List<Passing> passing, Action during) {
			if (walk != null && !returns) return walks();
			if (!attackers.of(player).isEmpty()) return Taken.NO;
			if (walk != null && isAway(passing, ahead(walk))) return walks();
			walk = null;
			Grid now = Walking.around(player);
			Pos place = Walking.place(player, now);
			// A fight goes where it wants to.
			if (place.equals(from) || during != null && during.outlasts(Interruption.ATTACKED)) {
				return isAway(passing, List.of(Spot.of(grid, from))) ? Taken.NO : Taken.STANDING;
			}
			PathFinder.Result way = PathFinder.search(now, place, Goal.at(from), MOST_PLACES);
			if (!way.found()) return Taken.NO;
			if (!isAway(passing, way.steps().stream().map(step -> Spot.of(now, step)).toList())) return Taken.STANDING;
			goes(now, place, way.steps(), true);
			return walks();
		}
	}
}
