package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Sight;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Obstacle;
import wayfarer.core.road.RoadPlan;
import wayfarer.core.road.RoadProgress;
import wayfarer.core.road.RoadSearch;
import wayfarer.core.road.WideningSearch;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Making a road. Again and again the player does one small thing, which is to walk a few steps or to dig one block, and then looks at
 * the world as it is by then. So nothing has to be remembered of what was done, and after one that goes wrong it just looks again.
 */
final class RoadWork implements Action {
	/**
	 * Design choice: how many places to look at in one game tick, so that a long search does not hold up the game. It takes 13 ticks at
	 * most for each width of the corridor. Measured in the game on natural terrain: 9 of 10 searches took 4 ticks or less. Cost: the
	 * player stands still meanwhile.
	 */
	private static final int PLACES = 2_000;
	/**
	 * Design choice: how long to wait for a player in the air to land, such as one pushed off a step, before looking at the world: they
	 * are in no place to stand then, and dig five times slower (vanilla {@code Player.getDestroySpeed}). To fall 3 blocks takes 9 ticks
	 * ({@code Body.fallTicks}). Cost: the answer to one who cannot land comes this much later.
	 */
	private static final int LANDING = WaitLimits.SECOND;
	/** The hint when something went wrong: the next call looks at the world anew, and tries every block again. */
	private static final String CALL_AGAIN = "call make_path again, or pick another target";
	/** The hint when there is no way without other means. */
	private static final String GO_ON_OTHERWISE = "call make_path to that place, then place_block where a floor is missing or break_block what it"
		+ " left alone, or pick another target";

	private final LocalPlayer player;
	private final RoadProgress progress;
	/** The blocks that could not be dug, so that the road leads around them from then on. */
	private final Set<Pos> kept = new HashSet<>();
	/** Presses nothing. */
	private final ClientInput rest = new ClientInput();
	private RoadPlan plan = new RoadPlan(List.of());
	/** The search for the next part of the road, or null while there is still something to do on this one. */
	private WideningSearch search;
	/** The small thing that the player is doing, or null while they look at the world. */
	private Action running;
	/** The block that this is to get out of the way, or null for a walk. */
	private Pos digging;
	private int dug;
	/** The reply to the last small thing that went wrong, or null. */
	private ToolResult failure;
	/** The same for the last block that could not be dug. */
	private ToolResult failedDig;
	/** How many ticks the player has been in the air without doing anything. */
	private int airborne;

	RoadWork(LocalPlayer player, RoadProgress progress) {
		this.player = player;
		this.progress = progress;
	}

	@Override
	public String doing() {
		return "making a path to " + text(target());
	}

	@Override
	public ClientInput input() {
		return running == null ? rest : running.input();
	}

	@Override
	public int maxTicks() {
		return RoadProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		if (running != null) goOn(last);
		if (running != null) return null;
		ToolResult reply = next();
		// In the same tick, so that the player does not stand still before each small thing.
		if (running != null) goOn(last);
		return reply;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing() + ", at " + here(), ErrorCode.STUCK);
	}

	/** Goes on with the small thing, and takes note of how it ended if it did. In the {@code last} tick it ends in any case. */
	private void goOn(boolean last) {
		ToolResult result = running.tick();
		if (result == null && last) result = running.interrupted(Interruption.CANCELLED);
		if (result == null) return;
		if (!result.ok()) {
			failure = result;
			progress.failed();
			if (digging != null) {
				kept.add(digging);
				failedDig = result;
			}
		} else if (digging != null) {
			dug++;
		}
		running = null;
	}

	/** Looks at the world and begins the next small thing, or goes on searching; answers the reply when the work is over. */
	private ToolResult next() {
		RoadGround ground = new RoadGround(player, kept);
		Pos place = Walking.place(player, ground);
		if (progress.isOver(place)) return report(place);
		airborne = player.onGround() ? 0 : airborne + 1;
		if (airborne > 0 && airborne <= LANDING) return null;
		progress.at(place);
		boolean there = place.equals(target());
		boolean inside = PlayerMotion.of(player).isInside(place);
		if (there && inside) return report(place);
		if (progress.isStuck()) return stuck(place);
		if (there) {
			walk(ground, place, List.of());
			return null;
		}
		if (search != null) return search(place);
		switch (plan.next(ground, place)) {
			case RoadPlan.Next.Dig(Pos block) -> {
				// Beside the block that holds them up, the player could stand on the one to dig, or not see it.
				if (inside) dig(ground, block);
				else walk(ground, place, List.of());
			}
			case RoadPlan.Next.Walk(List<Pos> route) -> walk(ground, place, route);
			case RoadPlan.Next.LookAgain() -> {
				search = new WideningSearch(ground, progress.trip(), plan.before(place), place);
				return search(place);
			}
		}
		return null;
	}

	/** Goes on with the search; answers the reply when there is no way. */
	private ToolResult search(Pos place) {
		RoadSearch.Result result = search.advance(PLACES);
		if (result == null) return null;
		search = null;
		plan = new RoadPlan(result.steps());
		return result.found() ? null : noWay(place, result);
	}

	/**
	 * Begins to dig the block, or first a plant in front of it, which a road leads through but nobody can reach through. A block that
	 * must stay, which only its own look at the world tells for some, is kept.
	 */
	private void dig(RoadGround ground, Pos block) {
		BlockPos pos = new BlockPos(block.x(), block.y(), block.z());
		BlockPos front = Sight.of(player, pos).blocker();
		Ready ready = Breaking.ready(player, front != null && isPlant(ground, front) ? front : pos, false);
		if (ready.action() == null) kept.add(block);
		else begin(ready.action(), block);
	}

	private static boolean isPlant(RoadGround ground, BlockPos pos) {
		Pos at = new Pos(pos.getX(), pos.getY(), pos.getZ());
		return ground.cell(at).kind() == Cell.Kind.OPEN && ground.material(at).natural();
	}

	/** Begins to walk along these places, or with none only to the middle of {@code place}. */
	private void walk(RoadGround ground, Pos place, List<Pos> route) {
		Goal end = Goal.at(route.isEmpty() ? place : route.getLast());
		begin(Walking.along(player, ground, end, place, route), null);
	}

	private void begin(Action action, Pos block) {
		running = action;
		digging = block;
	}

	/** The answer at the target, or on the way there when the call has gone on for long enough. */
	private ToolResult report(Pos place) {
		int left = progress.trip().left(place);
		return ToolResult.ok(Kv.of("OK").put("pos", here()).put("left", left > 0 ? left : null).put("dug", dug > 0 ? dug : null));
	}

	/** The answer when one small thing after another went wrong: why the last one did. */
	private ToolResult stuck(Pos place) {
		return ToolResult.error(ErrorCode.STUCK, "could not get on toward " + text(target()) + ": " + failure.reason() + soFar(place), CALL_AGAIN);
	}

	private ToolResult noWay(Pos place, RoadSearch.Result result) {
		if (result.failure() == RoadSearch.Failure.START_NOT_STANDABLE) return Walking.notStanding(player, soFar(place));
		String limit = result.failure() == RoadSearch.Failure.SEARCH_LIMIT ? " found within the search limit" : "";
		String obstacles = result.obstacles().stream().map(RoadWork::text).collect(Collectors.joining(", "));
		return ToolResult.error(ErrorCode.NO_PATH, "no way to " + text(target()) + " by walking and digging" + limit
			+ "; the nearest place it can get to is " + text(result.nearest()) + (obstacles.isEmpty() ? "" : "; what it left alone, not always in the way: " + obstacles)
			+ (failedDig == null ? "" : "; one block could not be dug: " + failedDig.reason()) + soFar(place),
			failedDig == null ? GO_ON_OTHERWISE : CALL_AGAIN);
	}

	/** What the call has done until now, to add to an error; nothing if that is nothing. */
	private String soFar(Pos place) {
		if (dug == 0 && place.equals(progress.trip().origin())) return "";
		return "; you got as far as " + here() + (dug > 0 ? ", dug=" + dug : "");
	}

	private static String text(Obstacle obstacle) {
		return switch (obstacle) {
			case NOT_LOADED -> "blocks that are not loaded yet";
			case NOT_NATURAL -> "blocks that are not natural";
			case UNBREAKABLE -> "blocks that you cannot break";
			case FLUID -> "water or lava";
			case LOOSE -> "loose blocks such as gravel";
		};
	}

	private Pos target() {
		return progress.trip().target();
	}

	private String here() {
		return BlockSurroundings.text(player.blockPosition());
	}

	private static String text(Pos p) {
		return Coords.block(p.x(), p.y(), p.z());
	}
}
