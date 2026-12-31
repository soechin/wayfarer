package wayfarer.client.escaping;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Shelter;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.Breath;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.DragonRules;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** The player walks out of the breath of the ender dragon. Nobody waits for the reply, so that is the line of news about it. */
final class OutOfBreath implements Action {
	/** Design choice: enough for all places within 20 blocks, more than two clouds beside each other reach. Cost: out of more of them there is no way. */
	private static final int MOST_PLACES = 2000;
	/** Derived: how far from the middle somebody can be who waits there for the dragon, and whom a cloud has driven away. Who is farther away stays where they are. */
	private static final int WAITS = DragonRules.FARTHEST + Breath.GROWN;
	/** Design choice: how often to look for a better way, because clouds come and grow. Cost: they walk on into a new one for so long. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND / 2;
	private final LocalPlayer player;
	private final ClientInput rest = new RestInput();
	/** The walk, or null while they are in the air. */
	private Action walk;
	/** How many ticks they have been in the air. */
	private int airborne;
	private int sinceLook;

	OutOfBreath(LocalPlayer player) {
		this.player = player;
	}

	/** Begins to walk, or goes on another way; answers whether there is one. */
	boolean begins() {
		sinceLook = 0;
		// Out of one cloud and through the next one, when there is no other way.
		Grid grid = Walking.around(player).throughBreath();
		Pos place = Walking.place(player, grid);
		Breath breath = Breath.around(player, PathFinder.MAX_DISTANCE);
		List<Pos> steps = Shelter.targets(player, grid, breath, WAITS).stream().map(target -> PathFinder.search(grid, place, target, MOST_PLACES))
			.filter(PathFinder.Result::found).findFirst().map(PathFinder.Result::steps).orElse(List.of());
		if (steps.isEmpty()) return false;
		walk = Walking.sprinting(player, grid, Goal.at(steps.getLast()), place, steps);
		return true;
	}

	/** How the line about it begins. */
	static Kv told() {
		return Kv.of("attacked").put("by", "ender_dragon").put("with", "dragon_breath");
	}

	@Override
	public String doing() {
		return "getting out of dragon's breath";
	}

	@Override
	public Phrase title() {
		return HudText.LEAVING_BREATH.of();
	}

	@Override
	public ClientInput input() {
		return walk == null ? rest : walk.input();
	}

	/** Nobody waits for it. */
	@Override
	public int maxTicks() {
		return Integer.MAX_VALUE;
	}

	/** The breath hurts more than a mob. */
	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.IN_BREATH || why == Interruption.ATTACKED;
	}

	@Override
	public ToolResult tick() {
		if (walk != null && ++sinceLook > BETWEEN_LOOKS && !PlayerMotion.inTheAir(player)) begins();
		if (walk != null && walk.tick() == null) return null;
		walk = null;
		if (!Breath.hurts(player)) return over(null);
		airborne = PlayerMotion.inTheAir(player) ? airborne + 1 : 0;
		return airborne > 0 && airborne <= WaitLimits.LANDING || begins() ? null : over("stuck");
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		if (walk != null) walk.interrupted(why);
		return over(why.word(player));
	}

	/** @param stopped why it is over although the player is not out, or null */
	private ToolResult over(String stopped) {
		boolean here = !Interruption.OTHER_DIMENSION.equals(stopped);
		return ToolResult.ok(told().put("out", stopped == null ? true : null).put("stopped", stopped)
			.put("pos", here ? Coords.block(player.getX(), player.getY(), player.getZ()) : null).put("health", player.getHealth()));
	}
}
