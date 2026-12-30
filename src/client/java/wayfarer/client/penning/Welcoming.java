package wayfarer.client.penning;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import wayfarer.client.control.Action;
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
import wayfarer.core.nav.Pos;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Gate;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;

/**
 * Stands in the pen where the lead draws the animal right up to the closed gate, and opens that once the animal is there. Then it is in within a second, and
 * fills the gate on the way, so that hardly anything else gets out. Client thread only.
 */
final class Welcoming implements Action {
	/** Design choice: how long the player waits for the animal and for a good moment. Cost: in a full pen that may never come, and the call ends. */
	private static final int MAX_TICKS = 20 * WaitLimits.SECOND;

	private final LocalPlayer player;
	private final Mob animal;
	private final Enclosure pen;
	private final Motions motions;
	private final Gate gate;
	private final SmallThings doing = new SmallThings();
	private ToolResult opened;
	private int ticks;
	/** For how long the player has stood where another animal was in the way behind the gate. */
	private int pushed;
	/** Whether the player has gone to where the lead draws the animal to the gate. */
	private boolean drawn;

	Welcoming(LocalPlayer player, Mob animal, Enclosure pen, Motions motions, Gate gate) {
		this.player = player;
		this.animal = animal;
		this.pen = pen;
		this.motions = motions;
		this.gate = gate;
	}

	@Override
	public String doing() {
		return "opening the gate for it";
	}

	@Override
	public Phrase title() {
		return HudText.PENNING.of(Names.of(animal.getType()));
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
		doing.goOn();
		if (opened != null) return opened;
		if (doing.running() != null) return null;
		if (animal.getLeashHolder() != player) return ToolResult.error(ErrorCode.NOT_PENNED, "it has come off the lead");
		// The gate can close on it, and then it comes out of the planks on this side.
		if (pen.holds(PenWorld.footprint(animal))) return ToolResult.ok("OK");
		boolean taken = PenWorld.isDoorwayTaken(player.level(), pen, gate, animal);
		if (ticks > MAX_TICKS) {
			return taken ? ToolResult.error(ErrorCode.NOT_PENNED, "other animals stand behind the gate and leave no room for it") : notComing();
		}
		if (taken && pushed <= WaitLimits.BLOCKED) {
			// Whoever stands there goes aside for the player as a rule. One in a corner of the fence cannot, and goes away by itself once the player gives way.
			pushed++;
			walk(gate.inside());
		} else if (taken || !gate.isAt(PenWorld.footprint(animal)) || PenWorld.spot(player, gate) == null) {
			if ((!drawn || motions.stands(animal)) && !draw()) return notComing();
		} else if (motions.isGoodToOpen(animal, ticks)) {
			doing.begin(Switching.ready(player, BlockSurroundings.at(gate.pos()), SwitchRules.OPEN), result -> opened = result);
		}
		return null;
	}

	/** Then the player leads it around, see {@link Bringing}. */
	private static ToolResult notComing() {
		return ToolResult.error(ErrorCode.STUCK, "it does not come to the gate");
	}

	/** Goes to where the lead draws it to the gate from where it is now; answers whether there is such a place. */
	private boolean draw() {
		drawn = true;
		Grid grid = Walking.around(player);
		Pos best = PenWorld.drawing(player, pen, gate, animal).place(PenWorld.footprint(animal),
			place -> Imagined.ask(player, Access.feet(grid, place), () -> PenWorld.spot(player, gate)) != null);
		if (best != null && !best.equals(Walking.place(player, grid))) walk(best);
		return best != null;
	}

	private void walk(Pos place) {
		doing.begin(Walking.to(player, Walking.around(player), Goal.at(place), null), _ -> {
		});
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
