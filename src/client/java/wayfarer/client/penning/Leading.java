package wayfarer.client.penning;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.penning.LeadPace;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/** Walks somewhere with an animal on the lead, no faster than it follows, on ways that {@code goto} would take, too. Client thread only. */
final class Leading implements Action {
	/** The hint when there is no way. */
	static final String WITH_GOTO = "call goto to there, which opens doors on the way, then call pen_animal again";

	private final LocalPlayer player;
	private final Mob animal;
	private final Goal goal;
	private final LeadPace pace = new LeadPace();
	private final ClientInput rest = new RestInput();
	private LeadPace.State state = LeadPace.State.WALK;
	/** The walk to the goal or back to the animal, or null before it begins. */
	private Action walk;

	Leading(LocalPlayer player, Mob animal, Pos goal) {
		this.player = player;
		this.animal = animal;
		this.goal = Goal.at(goal);
	}

	@Override
	public String doing() {
		return "leading it to " + Walking.text(goal);
	}

	@Override
	public Phrase title() {
		return HudText.PENNING.of(Names.of(animal.getType()));
	}

	@Override
	public Way way() {
		return walk == null ? null : walk.way();
	}

	@Override
	public ClientInput input() {
		return walk == null || state == LeadPace.State.WAIT ? rest : walk.input();
	}

	@Override
	public int maxTicks() {
		return WaitLimits.LONGEST_CALL;
	}

	@Override
	public ToolResult tick() {
		if (animal.getLeashHolder() != player) return ToolResult.error(ErrorCode.NOT_PENNED, "it has come off the lead");
		// Vanilla: it walks by itself until the lead pulls, which is from there on, measured to the front of the animal (Leashable.checkElasticInteractions).
		LeadPace.State now = pace.tick(animal.leashDistanceTo(player), animal.leashElasticDistance());
		if ((now == LeadPace.State.FETCH) != (state == LeadPace.State.FETCH)) walk = null;
		state = now;
		return switch (state) {
			case WALK -> walk(goal);
			case WAIT -> null;
			case FETCH -> {
				// When that ends otherwise, the animal has gone on meanwhile, or something was in the way.
				ToolResult result = walk(Goal.at(BlockSurroundings.pos(animal.blockPosition())));
				if (result != null && result.code() == ErrorCode.NO_PATH) pace.noWay();
				yield null;
			}
			case GIVE_UP -> ToolResult.error(ErrorCode.NOT_PENNED, "it does not follow you");
		};
	}

	private ToolResult walk(Goal to) {
		if (walk == null) {
			Ready ready = Walking.to(player, Walking.around(player), to, WITH_GOTO);
			if (ready.action() == null) return ready.answer();
			walk = ready.action();
		}
		ToolResult result = walk.tick();
		if (result != null) walk = null;
		return result;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
