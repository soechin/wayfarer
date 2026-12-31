package wayfarer.client.penning;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import wayfarer.client.control.Action;
import wayfarer.client.control.RestInput;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Gate;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * Goes on into the pen from the open gate, no faster than the animal on the lead before it follows, so that it comes in as well. It ends at once when another
 * animal comes behind the gate: the two would push each other in it, and the faster one would get out. Client thread only.
 */
final class LeadingIn implements Action {
	private final LocalPlayer player;
	private final Mob animal;
	private final Enclosure pen;
	private final Motions motions;
	private final Gate gate;
	private final ClientInput rest = new RestInput();
	private final Action walk;
	private int waited;

	/** @param place where the player goes, see {@link Enclosure#waitingPlace} */
	LeadingIn(LocalPlayer player, Mob animal, Enclosure pen, Motions motions, Gate gate, Pos place) {
		this.player = player;
		this.animal = animal;
		this.pen = pen;
		this.motions = motions;
		this.gate = gate;
		walk = new Leading(player, animal, place);
	}

	@Override
	public String doing() {
		return "leading it into the pen";
	}

	@Override
	public Phrase title() {
		return walk.title();
	}

	@Override
	public Way way() {
		return walk.way();
	}

	@Override
	public ClientInput input() {
		return waited > 0 ? rest : walk.input();
	}

	@Override
	public int maxTicks() {
		return walk.maxTicks();
	}

	@Override
	public ToolResult tick() {
		if (pen.holds(PenWorld.footprint(animal)) && !motions.catches(gate, animal)) return ToolResult.ok("OK");
		if (PenWorld.isDoorwayTaken(player.level(), pen, gate, animal)) return ToolResult.error(ErrorCode.STUCK, "another animal came into its way behind the gate");
		ToolResult result = waited > 0 ? null : walk.tick();
		if (waited == 0 && (result == null || !result.ok())) return result;
		return ++waited <= WaitLimits.BLOCKED ? null : ToolResult.error(ErrorCode.STUCK, "it does not come through the gate");
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
