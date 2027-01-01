package wayfarer.client.penning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SentLook;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.switching.Switching;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Imagined;
import wayfarer.client.world.Names;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Footprint;
import wayfarer.core.penning.Gate;
import wayfarer.core.penning.PenRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;
import wayfarer.core.switching.SwitchRules;

/**
 * Closes the gate of a pen from the side of it where the player is. When somebody is in it, they push them out of it, and when somebody hides it, they go to
 * where they see it. Client thread only.
 */
final class Closing implements Action {
	/**
	 * Design choice: how long the player tries. Derived: an animal sets out about every 6 seconds (vanilla {@code RandomStrollGoal}: one tick in 120), so that
	 * who stands in the gate and cannot be pushed out of it has gone on by then as a rule. Cost: the AI hears only then that the gate is still open.
	 */
	static final int MAX_TICKS = 30 * WaitLimits.SECOND;
	/** Design choice: how many places are looked at for one from which they see the gate; there are fewer in reach of it. Cost: none seen. */
	private static final int PLACES = 200;

	private final LocalPlayer player;
	private final Enclosure pen;
	private final Motions motions;
	private final Gate gate;
	private final boolean inside;
	private SmallThings doing = new SmallThings();
	/** Whether what the player does now is to make room in the gate. */
	private boolean makesRoom;
	private int ticks;

	Closing(LocalPlayer player, Enclosure pen, Motions motions, Gate gate) {
		this.player = player;
		this.pen = pen;
		this.motions = motions;
		this.gate = gate;
		inside = pen.holds(PenWorld.footprint(player));
	}

	/**
	 * Clicks on the gate at once when the player can still close it, for one who has to stop what they do in this moment.
	 *
	 * @return whether they have
	 */
	static boolean now(LocalPlayer player, Motions motions, Gate gate) {
		if (!PenWorld.isOpen(player.level(), gate) || motions.isBlocked(gate) || Hand.busy(player) != null || player.isDeadOrDying()) return false;
		BlockHitResult spot = PenWorld.spot(player, gate);
		if (spot == null) return false;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, spot.getLocation());
		SentLook.sendAsItIs(player);
		Minecraft.getInstance().gameMode.useItemOn(player, InteractionHand.MAIN_HAND, spot);
		return true;
	}

	@Override
	public String doing() {
		return "closing the gate";
	}

	@Override
	public Phrase title() {
		return HudText.SWITCHING.of(Names.of(player.level().getBlockState(BlockSurroundings.at(gate.pos()))));
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return MAX_TICKS + SwitchRules.Kind.DOOR.maxTicks();
	}

	@Override
	public ToolResult tick() {
		ticks++;
		if (makesRoom && !motions.isTaken(gate)) stop();
		doing.goOn();
		if (doing.running() != null) return null;
		if (!PenWorld.isOpen(player.level(), gate)) return ToolResult.ok("OK");
		if (ticks > MAX_TICKS) return PenRules.taken();
		if (motions.isBlocked(gate)) makeRoom();
		else if (PenWorld.spot(player, gate) == null) goToSeeIt();
		else doing.begin(Switching.ready(player, BlockSurroundings.at(gate.pos()), SwitchRules.CLOSED), _ -> {
		});
		return null;
	}

	/**
	 * Goes right up to the gate, whoever is in it: on the way they come between them and whoever is on their side, and push the one back out of the gate to the
	 * other side, and the other away from it. A player who is in the way themselves goes out of it, or stands still when they only come toward it.
	 */
	private void makeRoom() {
		Footprint you = PenWorld.footprint(player);
		if (!motions.isTaken(gate)) {
			if (gate.catches(you, you)) walk();
		} else if (gate.fills(you)) {
			if (motions.catches(gate, player)) walkToMakeRoom(walking());
		} else {
			walkToMakeRoom(!gate.isBefore(you, inside) ? walking()
				: Ready.to(new AlongGate(player, gate, 0, () -> gate.fills(PenWorld.footprint(player)), "somebody is in the gate", WaitLimits.BLOCKED)));
		}
	}

	private void walkToMakeRoom(Ready ready) {
		makesRoom = true;
		doing.begin(ready, _ -> makesRoom = false);
	}

	/** Once there is room, the player closes the gate from where they are. If they went on, they could push an animal into it that only stands behind it. */
	private void stop() {
		doing.interrupt(Interruption.CANCELLED);
		doing = new SmallThings();
		makesRoom = false;
	}

	private void walk() {
		doing.begin(walking(), _ -> {
		});
	}

	private Ready walking() {
		return Walking.to(player, Walking.around(player), Goal.at(inside ? gate.inside() : gate.outside()), null);
	}

	private void goToSeeIt() {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		PathFinder.Result way = PathFinder.search(grid, place, new Around(gate.pos(), player.blockInteractionRange(), at -> !at.equals(place) && seesIt(grid, at)), PLACES);
		if (!way.found()) walk();
		else if (!way.steps().isEmpty()) doing.begin(Ready.to(Walking.along(player, grid, Goal.at(way.steps().getLast()), place, way.steps(), false)), _ -> {
		});
	}

	private boolean seesIt(Grid grid, Pos place) {
		Vec3 feet = Access.feet(grid, place);
		Footprint there = new Footprint(feet.x, feet.y, feet.z, player.getBbWidth() / 2);
		return pen.holds(there) == inside && !gate.catches(there, there) && Imagined.ask(player, feet, () -> PenWorld.spot(player, gate)) != null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
