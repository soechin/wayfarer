package wayfarer.client.nav;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Bubbles;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Walker;
import wayfarer.core.result.ToolResult;

/**
 * Lets a player in the air come down, also one who flies or who stands on something that is no floor, and gets one out of a bubble column or out of the
 * scaffolding that they have sunk into, because nobody can tell yet where their way begins. The reply then says no more than that, so what they are to do needs another start from there, see {@link #isDown}.
 * On a ladder nobody lets go: a way that climbs begins there, and for what does not climb the player gets off it first, see {@link GettingOff}.
 */
public final class Landing implements Action {
	/** The reply when they are down. It is not for the AI. */
	static final ToolResult DOWN = ToolResult.ok("landed");
	/**
	 * Derived: in a bubble column without a way out at the side, such as a water elevator, the player gets up to 42 blocks up or 18 down in this time
	 * (vanilla {@code Entity.handleOnInsideBubbleColumn}, 0.7 and 0.3 a tick).
	 */
	private static final int MAX_TICKS = WaitLimits.COMING_DOWN;

	private final LocalPlayer player;
	private final boolean climbs;
	private final Goal goal;
	private final String doing;
	private final Phrase title;
	private final WalkInput input = new WalkInput();
	private final SteppingDown stepping = new SteppingDown();
	private boolean steps;
	private int ticks;

	private Landing(LocalPlayer player, boolean climbs, Goal goal, String doing, Phrase title) {
		this.player = player;
		this.climbs = climbs;
		this.goal = goal;
		this.doing = doing;
		this.title = title;
	}

	/**
	 * For one who climbs from there where there is something to climb.
	 *
	 * @param goal  see {@link #toward}, for what they are to do from there
	 * @param doing what they are doing for that, see {@link #doing}
	 * @param title the same for the screen, see {@link #title}
	 */
	public static Landing toClimb(LocalPlayer player, Goal goal, String doing, Phrase title) {
		return new Landing(player, true, goal, doing, title);
	}

	/** For one who does not climb: they come down, or get off what they climb, or the answer to one who does not get off it. The arguments are those of {@link #toClimb}. */
	public static Ready ready(LocalPlayer player, String doing, Phrase title) {
		return GettingOff.isNeeded(player) ? GettingOff.ready(player, doing, title) : Ready.to(new Landing(player, false, null, doing, title));
	}

	/** Whether a player who does not climb has to do that first. */
	public static boolean isNeeded(LocalPlayer player) {
		return isInTheAir(player, Walking.around(player)) || GettingOff.isNeeded(player);
	}

	/** The same for one who climbs. */
	public static boolean isNeededToClimb(LocalPlayer player) {
		return isInTheAir(player, Walking.climbing(player));
	}

	/**
	 * Whether they are inside scaffolding with nothing under it. Vanilla: whoever sneaks on top of it sinks into it, its bottom holds them up, and
	 * jump takes them out again ({@code ScaffoldingBlock.getCollisionShape}).
	 */
	static boolean hasSunk(LocalPlayer player) {
		return LevelGrid.climbing(player).cell(BlockSurroundings.pos(player.blockPosition())).kind() == Cell.Kind.PLATFORM;
	}

	/**
	 * Whether the player is in the air, too high above the floor to walk and beside or above the water rather than in it, or a bubble column holds
	 * them, unless they stand where they can walk off; or on something that is no floor, from which they get down, or in it. Who flies is in the air
	 * wherever they are, because they step on nothing.
	 */
	private static boolean isInTheAir(LocalPlayer player, Grid grid) {
		if (canStopFlying(player) || hasSunk(player) || SteppingDown.isNeeded(player, grid)) return true;
		Pos place = Walking.place(player, grid);
		boolean stands = grid.standable(place) || grid.hangs(place);
		boolean inAir = !player.onGround() && !grid.swims(place) && !stands;
		return inAir || !(player.onGround() && stands) && Bubbles.hold(grid, PlayerMotion.of(player));
	}

	/**
	 * Ends the flight of a player who comes down on something then, or into water. Vanilla: no fall hurts who may fly ({@code Player.causeFallDamage}), but
	 * the void does, and in lava they would have to get out first.
	 */
	public static void stopFlying(LocalPlayer player) {
		if (!canStopFlying(player) || !comesDown(player, player.level())) return;
		player.getAbilities().flying = false;
		player.onUpdateAbilities();
	}

	/** Vanilla: a spectator always flies ({@code LocalPlayer.aiStep}). */
	private static boolean canStopFlying(LocalPlayer player) {
		return player.getAbilities().flying && !player.isSpectator();
	}

	/** Whether there is something below the player that holds them, or water, before any lava. The game knows nothing of what is not loaded. */
	private static boolean comesDown(LocalPlayer player, Level level) {
		AABB body = player.getBoundingBox();
		for (double y = body.minY; y > level.getMinY(); y--) {
			AABB next = body.setMinY(y - 1).setMaxY(y);
			if (level.getBlockStates(next).anyMatch(state -> state.is(Blocks.LAVA))) return false;
			if (level.containsAnyLiquid(next) || level.getBlockCollisions(player, next).iterator().hasNext()) return true;
		}
		return false;
	}

	/** Whether that is the reply after which the player has only come down. On any thread. */
	public static boolean isDown(ToolResult reply) {
		return reply.equals(DOWN);
	}

	@Override
	public String doing() {
		return doing;
	}

	@Override
	public Phrase title() {
		return title;
	}

	@Override
	public Goal toward() {
		return goal;
	}

	@Override
	public ClientInput input() {
		return steps ? stepping.input() : input;
	}

	@Override
	public int maxTicks() {
		return MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		stopFlying(player);
		Grid grid = climbs ? Walking.climbing(player) : Walking.around(player);
		steps = stepping.goesOn(player, grid);
		if (!steps && (!isInTheAir(player, grid) || !climbs && GettingOff.isNeeded(player))) return DOWN;
		if (++ticks >= MAX_TICKS) return Walking.notStanding(player, "");
		if (steps) return null;
		Motion motion = PlayerMotion.of(player);
		if (Bubbles.hold(grid, motion)) getOut(Bubbles.out(grid, motion));
		// A part of the body can still be in a waterfall. Jump, which keeps a player at the surface elsewhere, would take them up along it.
		else if (player.isInWater()) input.sneak(Keys.NONE, false);
		else input.set(Keys.NONE, hasSunk(player), false);
		return null;
	}

	/** Swims out of the bubble column, or with null lets it carry the player on to where there is a way out. */
	private void getOut(Walker.Move out) {
		if (out != null) player.setYRot(out.yaw());
		input.set(out == null ? Keys.NONE : out.keys(), out != null, false);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return Walking.interrupted(player, why);
	}
}
