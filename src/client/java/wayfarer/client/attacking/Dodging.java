package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Input;
import wayfarer.client.control.Action;
import wayfarer.client.control.Aside;
import wayfarer.client.control.UseKey;
import wayfarer.client.nav.SteppingDown;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.Dodge;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.attacking.Hurt;
import wayfarer.core.attacking.Outlook;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.List;
import java.util.stream.Stream;

/**
 * Lets the player step aside from arrows and blows of mobs that they do not fight, or raise their shield, whatever they are doing. To be asked after
 * {@link Defending}, which fights those that they get to. Client thread only.
 */
public final class Dodging implements Aside {
	/**
	 * Derived: a walk of 4.3 blocks a second (vanilla) takes them so far in the time that {@link Dodge} gives them to get back. So whoever is farther away does not
	 * try, such as after a teleport.
	 */
	private static final double FARTHEST = 4.3;

	private final Attackers attackers;
	/** Null while nothing threatens the player. It knows the player and with them their whole world, so none is kept longer. */
	private Moves moves;
	/** Where they were to go back to the last time, see {@link Moves#places}. */
	private List<Goal> last = List.of();

	public Dodging(Attackers attackers) {
		this.attackers = attackers;
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) moves = null;
		});
	}

	@Override
	public Taken takes(LocalPlayer player, Action during) {
		if (moves != null && (moves.player != player || moves.isTooFar())) moves = null;
		if (!isPossible(player) || during != null && during.outlasts(Action.Interruption.ATTACKED)) {
			moves = null;
			return Taken.NO;
		}
		if (moves == null) moves = new Moves(player, last);
		Taken taken = moves.next(attackers.notFought(player), during);
		last = moves.back;
		if (moves.isOver()) moves = null;
		return taken;
	}

	/** Whoever jumps over a gap has to get to the other side, and whoever is in lava out of it. */
	private boolean isPossible(LocalPlayer player) {
		boolean goesOn = PlayerMotion.inTheAir(player) && (moves == null || !moves.dodge.isAway());
		return !goesOn && !player.isSpectator() && !player.getAbilities().invulnerable && !player.isSleeping() && !player.isInLava();
	}

	@Override
	public Phrase quickMove() {
		return moves.move;
	}

	@Override
	public ClientInput input() {
		return moves.input();
	}

	/** From when something begins to threaten the player until nothing does any more and they are back. */
	private static final class Moves {
		private final LocalPlayer player;
		private final Harm harm;
		private final Shield shield;
		private final Steps steps;
		private final SteppingDown down = new SteppingDown();
		private final Dodge dodge = new Dodge();
		/** Where they can go on with what they are doing: where they stand, or on a walk the step that they have reached last and the next one. */
		private List<Goal> back;
		private boolean over;
		private boolean steppingDown;
		private Taken taken = Taken.NO;
		/** Where they looked when they last went on with what they are doing: its keys lead there, also once they have turned to step aside or to raise the shield. */
		private double facing;
		/** What they do in this tick against what threatens them, or null, as on the way back. */
		private Phrase move;

		Moves(LocalPlayer player, List<Goal> back) {
			this.player = player;
			this.back = back;
			harm = new Harm(player);
			shield = new Shield(player);
			steps = new Steps(player, shield);
		}

		ClientInput input() {
			return steppingDown ? down.input() : steps.input();
		}

		boolean isOver() {
			return over;
		}

		/** Whether they are so far from where they were that they do not get back. */
		boolean isTooFar() {
			return dodge.isAway() && back.stream().allMatch(goal -> Math.hypot(goal.x() - player.getX(), goal.z() - player.getZ()) > FARTHEST);
		}

		Taken next(List<Mob> mobs, Action during) {
			if (taken == Taken.NO) facing = player.getYRot();
			taken = react(mobs, during);
			return taken;
		}

		private Taken react(List<Mob> mobs, Action during) {
			harm.take(player);
			shield.watch(mobs);
			steps.watch(mobs);
			Motion motion = PlayerMotion.of(player);
			if (!dodge.isAway()) back = places(during, motion);
			boolean struck = mobs.stream().anyMatch(this::strikes);
			List<Mob> due = mobs.stream().filter(mob -> MobFacts.shoots(mob) || strikes(mob)).toList();
			Hurt hurt = harm.hurt(player);
			Around now = steps.threats(due, null, hurt, false);
			over = mobs.isEmpty() && now.shots().isEmpty() && !dodge.isAway();
			if (over) return Taken.NO;

			// From a mob beside them they would step aside again and again, so while they are doing something only the shield helps against it.
			boolean stays = Steps.hangs(player) || player.input.keyPresses.shift() || during != null && struck;
			var grid = Walking.around(player);
			Ground ground = stays ? Steps.NO_GROUND : Ground.andBack(grid);
			Pos place = Walking.place(player, grid);
			Outlook goesOn = Footwork.outlook(stays ? Steps.NO_GROUND : new Ground(grid), place, motion, during == null ? Step.NONE : pressed(), now);
			boolean needed = dodge.isNeeded(goesOn, isBack(motion));
			// On something that is no floor, such as a stalagmite, there is no way to step aside.
			steppingDown = (needed || steppingDown) && !stays && down.goesOn(player);
			move = steppingDown ? HudText.STEPPING_ASIDE.of() : null;
			if (steppingDown) return Taken.MOVING;
			if (!needed) return Taken.NO;
			boolean sprints = player.getFoodData().hasEnoughFood();
			// Whoever already wants to be back while it still comes steps now to one side and now to the other.
			Goal goal = goesOn.loss() > 0 ? null : back.getLast();
			Choice open = Footwork.best(ground, place, motion, player.getYRot(), sprints, steps.threats(due, goal, hurt, false));
			Choice guarded = Shield.isReady(player) ? Footwork.best(ground, place, motion, player.getYRot(), sprints, steps.threats(due, goal, hurt, true)) : null;
			Choice next = dodge.next(goesOn, open, guarded);
			if (next == null) return Taken.NO;
			// Vanilla: whoever uses an item is slow, and cannot raise a shield.
			if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) ((UseKey) Minecraft.getInstance()).wayfarer$letGo();
			steps.take(next.step());
			if (next == guarded) shield.raise();
			else shield.lower();
			if (next == guarded) move = HudText.RAISING_SHIELD.of();
			else if (goesOn.loss() > 0) move = HudText.STEPPING_ASIDE.of();
			return next.step().stands() ? Taken.STANDING : Taken.MOVING;
		}

		/** Whether it is about to strike the player, and has not just done so. */
		private boolean strikes(Mob mob) {
			return !MobFacts.shoots(mob) && shield.quiet(mob) <= Footwork.OPEN && MobFacts.isAboutToHurt(player, mob);
		}

		private List<Goal> places(Action during, Motion motion) {
			Way way = during == null ? null : during.way();
			if (way == null || way.ahead().isEmpty()) {
				// They come back only roughly, which must not add up from arrow to arrow, also when nothing threatens them in between.
				return back.size() == 1 && isBack(motion) ? back : List.of(new Goal(player.getX(), player.getZ(), Body.HALF_WIDTH));
			}
			return way.ahead().stream().limit(2).map(spot -> new Goal(spot.x(), spot.z(), Body.HALF_WIDTH)).toList();
		}

		private boolean isBack(Motion motion) {
			return back.stream().anyMatch(goal -> motion.restsFrom(goal.x(), goal.z()) <= goal.within());
		}

		/** How they go on with what they are doing. */
		private Step pressed() {
			Input keys = player.input.keyPresses;
			int ahead = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
			int left = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
			Keys which = Stream.of(Keys.values()).filter(one -> one.ahead() == ahead && one.left() == left).findFirst().orElseThrow();
			return new Step(which, facing, keys.sprint() && ahead > 0, false);
		}
	}
}
