package wayfarer.client.penning;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import wayfarer.client.control.Action;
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

/**
 * Walks somewhere with an animal on the lead, no faster than it follows, on ways that {@code goto} would take, too, one {@link Stage} at a time. Client thread only.
 */
final class Leading implements Action {
	/** The hint when there is no way for a player without an animal. */
	static final String WITH_GOTO = "call goto to there, which opens doors on the way, then call pen_animal again";
	/** The same for one with an animal on the lead, which would break on the way of {@code goto}. */
	static final String CLEAR_THE_WAY = "call inspect_area around that nearest place to see what closes the way, open a gate there with switch_block or break a block with "
		+ "break_block, then call pen_animal again";

	private final LocalPlayer player;
	private final Mob animal;
	private final Goal goal;
	private LeadPace pace = new LeadPace();
	private final ClientInput rest = new RestInput();
	private LeadPace.State state = LeadPace.State.WALK;
	/** The walk to the goal or back to the animal, or null before it begins. */
	private Stage stage;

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
		return stage == null ? null : stage.walk().way();
	}

	@Override
	public ClientInput input() {
		return stage == null || state == LeadPace.State.WAIT ? rest : stage.walk().input();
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
		if ((now == LeadPace.State.FETCH) != (state == LeadPace.State.FETCH)) stage = null;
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

	/** Answers how it has ended, or null. Each part of a long way counts as a walk of its own for {@link LeadPace}. */
	private ToolResult walk(Goal to) {
		if (stage == null) {
			Stage next = Stage.toward(player, Walking.around(player), to, CLEAR_THE_WAY);
			if (next.walk() == null) return next.none();
			stage = next;
		}
		ToolResult result = stage.walk().tick();
		if (result == null) return null;
		boolean goesOn = result.ok() && !stage.whole();
		stage = null;
		if (!goesOn) return result;
		pace = new LeadPace();
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
