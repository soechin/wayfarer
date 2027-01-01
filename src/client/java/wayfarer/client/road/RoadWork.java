package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.placing.Placing;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Sight;
import wayfarer.client.world.Tools;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.observe.Coords;
import wayfarer.core.others.Matter;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.Obstacle;
import wayfarer.core.road.RoadPlan;
import wayfarer.core.road.RoadProgress;
import wayfarer.core.road.RoadSearch;
import wayfarer.core.road.WideningSearch;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Making a road. Again and again the player does one small thing, which is to walk a few steps, to dig or place one block, or to put up a
 * torch, and then looks at the world as it is by then. So nothing has to be remembered of what was done, and after one that goes wrong it just
 * looks again.
 */
final class RoadWork implements Action {
	/**
	 * Design choice: how many places to look at in one game tick, so that a long search does not hold up the game. Measured in the game
	 * in the Nether, with blocks to place: in 9 of 10 ticks this took less than half of the tick; 2,000 took up to three quarters. Cost:
	 * the player stands still meanwhile, for 26 ticks at most for each width of the corridor (derived from the most places that
	 * {@link RoadSearch} looks at).
	 */
	private static final int PLACES = 1_000;
	/** The hint when something went wrong: the next call looks at the world anew, and tries every block again. */
	private static final String CALL_AGAIN = "call make_path again with the same target; when that fails too, pick another target";
	/** The hint when there is no way without other means. */
	private static final String GO_ON_OTHERWISE = "call make_path to that nearest place, then break_block what is not natural in the way, or"
		+ " place_block where a floor is missing; when that fails too, make the path to a place more than " + WideningSearch.FARTHEST_ASIDE
		+ " blocks to one side first";
	/** The hint when more blocks could make a way. */
	private static final String GET_BLOCKS = "get more blocks to place (" + String.join(", ", FloorBlocks.ALL) + "), then call make_path"
		+ " again; when that fails too, pick another target";
	/**
	 * The hint when the player has only walked. Seen with a real AI: it called make_path 77 times in half an hour and goto 32 times, and 24 of
	 * those ways were open. Where the next one is not, make_path digs a new way beside one that goto would have found.
	 */
	private static final String WAS_OPEN = "this way was open, goto walks it as well; also to get back, call goto first, and make_path when goto"
		+ " finds no way";

	private final LocalPlayer player;
	private final RoadProgress progress;
	private final RoadAim aim;
	/** The places where a block could not be dug or placed, so that the road leads around them from then on. */
	private final Set<Pos> kept = new HashSet<>();
	/** Where it has placed blocks. */
	private final Set<Pos> own = new HashSet<>();
	/** For when the player does not walk. */
	private final ClientInput rest = new RestInput();
	private RoadPlan plan;
	/** The search for the next part of the road, or null while there is still something to do on this one. */
	private WideningSearch search;
	/** The small thing that the player is doing, or null while they look at the world. */
	private Action running;
	/** The block that this is to dig or to place, or null for a walk or a torch. */
	private Pos block;
	/** What is there before it is dug. */
	private BlockState toDig;
	/** Whether it is to place it. */
	private boolean places;
	/** Whether it is a torch. */
	private boolean lights;
	private int dug;
	private int placed;
	/** The reply to the last small thing that went wrong, or null. */
	private ToolResult failure;
	/** What went wrong with the last block that could not be dug or placed, or null. */
	private String failedBlock;
	/** What to do about that, or null if to call again changes nothing. */
	private String failedHint;
	/** How many ticks the player has been in the air without doing anything. */
	private int airborne;
	/** What to show of the work in this tick, or null before the first one. */
	private Way way;
	private Work work;

	RoadWork(LocalPlayer player, RoadProgress progress, RoadAim aim) {
		this.player = player;
		this.progress = progress;
		this.aim = aim;
		plan = new RoadPlan(List.of(), progress.trip());
	}

	@Override
	public String doing() {
		return "making a path to " + text(target());
	}

	@Override
	public Phrase title() {
		return HudText.MAKING_PATH.of(text(target()));
	}

	@Override
	public Way way() {
		return way;
	}

	@Override
	public Work work() {
		return work;
	}

	@Override
	public ClientInput input() {
		return running == null ? rest : running.input();
	}

	@Override
	public boolean spares(ItemStack stack) {
		return !Tools.isTool(stack);
	}

	@Override
	public int maxTicks() {
		return RoadProgress.MAX_TICKS;
	}

	@Override
	public boolean windsUp() {
		progress.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		ToolResult reply = advance(progress.tick());
		if (reply == null) look();
		return reply;
	}

	private ToolResult advance(boolean last) {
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

	/** Looks at what is left to do, only to show it. */
	private void look() {
		RoadGround ground = new RoadGround(player, aim, aim.kept().or(kept::contains), own);
		Pos place = Walking.place(player, ground);
		RoadPlan.Left left = plan.left(ground, place);
		List<Way.Spot> ahead = Stream.concat(Stream.of(place), left.route().stream()).map(at -> Way.Spot.of(ground, at)).toList();
		int all = progress.trip().left(progress.trip().origin());
		way = new Way(ahead, Way.Spot.of(ground, target()), Math.max(0, all - progress.trip().left(place)), all);
		// One look for all of them, that of the next one.
		BlockState floor = left.place().stream().findFirst().flatMap(next -> RoadBlocks.at(player, ground, next))
			.map(id -> Block.byItem(Carried.item(id)).defaultBlockState()).orElse(null);
		work = new Work(left.dig(), left.place(), floor, List.of());
	}

	/** Goes on with the small thing, and takes note of how it ended if it did. In the {@code last} tick it ends in any case. */
	private void goOn(boolean last) {
		ToolResult result = running.tick();
		if (result == null && last) result = running.interrupted(Interruption.CANCELLED);
		if (result == null) return;
		if (lights) {
			aim.torches().ended(result);
		} else if (!result.ok()) {
			failure = result;
			progress.failed();
			if (block != null) keep(result, CALL_AGAIN);
		} else if (block != null) {
			if (places) {
				placed++;
				own.add(block);
			} else {
				dug++;
				aim.dug().accept(toDig);
			}
		}
		running = null;
		lights = false;
	}

	/** Looks at the world and begins the next small thing, or goes on searching; answers the reply when the work is over. */
	private ToolResult next() {
		RoadGround ground = new RoadGround(player, aim, aim.kept().or(kept::contains), own);
		Pos place = Walking.place(player, ground);
		if (progress.isOver(place)) return report(place);
		if (ground.swims(place)) return ashore(ground, place);
		airborne = player.onGround() ? 0 : airborne + 1;
		if (airborne > 0 && airborne <= WaitLimits.LANDING) return null;
		progress.at(place);
		if (aim.enough().getAsBoolean()) return report(place);
		if (search == null && light(place)) return null;
		RoadPlan.Next next = plan.next(ground, place);
		// The place at the target can still need its sides, and a plant there dug for them.
		boolean there = place.equals(target()) && !(next instanceof RoadPlan.Next.Place || next instanceof RoadPlan.Next.Dig);
		boolean inside = PlayerMotion.of(player).isInside(place);
		if (there && inside) return report(place);
		if (progress.isStuck()) return stuck(place);
		if (there) {
			walk(ground, place, List.of());
			return null;
		}
		if (search != null) return search(place);
		switch (next) {
			// Beside the block that holds them up, the player could stand on the one to dig, or not see where it is or has to go.
			case RoadPlan.Next.Dig _, RoadPlan.Next.Place _ when !inside -> walk(ground, place, List.of());
			case RoadPlan.Next.Dig(Pos dig) -> dig(ground, dig);
			case RoadPlan.Next.Place(Pos floor) -> place(ground, floor);
			case RoadPlan.Next.Walk(List<Pos> route) -> walk(ground, place, route);
			case RoadPlan.Next.LookAgain() -> {
				search = new WideningSearch(ground, progress.trip(), plan.before(place), place);
				return search(place);
			}
		}
		return null;
	}

	/** Begins to swim to the shore from which the target seems soonest reached, where the road begins or goes on; answers the reply when there is none. */
	private ToolResult ashore(RoadGround ground, Pos place) {
		if (progress.isStuck()) return stuck(place);
		PathFinder.Result way = PathFinder.ashore(ground, place, progress.trip()::ticksLeft);
		if (!way.found()) return Walking.noShore(soFar(place));
		walk(ground, place, way.steps());
		return null;
	}

	/** Begins to put up a torch if the place needs one; answers whether it does. Not beside the block that holds the player up: that is no place of the road. */
	private boolean light(Pos place) {
		Ready torch = PlayerMotion.of(player).isInside(place) ? aim.torches().ready(place) : null;
		if (torch == null) return false;
		running = torch.action();
		block = null;
		lights = true;
		return true;
	}

	/** Goes on with the search; answers the reply when there is no way. When a place near the target has to do, the next search is for the road there. */
	private ToolResult search(Pos place) {
		RoadSearch.Result result = search.advance(PLACES);
		if (result == null) return null;
		search = null;
		if (result.near() != null) progress.endAt(result.near(), place);
		plan = new RoadPlan(result.steps(), progress.trip());
		return result.found() || result.near() != null ? null : noWay(place, result);
	}

	/** Begins to dig the block, or first a plant in front of it, which a road leads through but nobody can reach through. */
	private void dig(RoadGround ground, Pos dig) {
		BlockPos front = Sight.of(player, BlockSurroundings.at(dig)).blocker();
		BlockPos pos = front != null && ground.isPlant(BlockSurroundings.pos(front)) ? front : BlockSurroundings.at(dig);
		toDig = player.level().getBlockState(pos);
		// Only here it shows whether something is on the block. In the search it would take too long to look around each one.
		begin(NaturalDigging.ready(player, pos, aim.natural(), aim.with().apply(toDig)), dig, false);
	}

	/** Begins to place the block that {@link RoadBlocks#at} answers, which there is by then. */
	private void place(RoadGround ground, Pos floor) {
		begin(Placing.ready(player, BlockSurroundings.at(floor), new WantedBlock(RoadBlocks.at(player, ground, floor).orElseThrow(), Map.of())), floor, true);
	}

	/** Begins with one block, or keeps the place as it is, which only the rules for a single block tell for some. */
	private void begin(Ready ready, Pos block, boolean places) {
		running = ready.action();
		this.block = block;
		this.places = places;
		// The next call gets the same answer from here.
		if (running == null) keep(ready.answer(), null);
	}

	/** Keeps the place of the block as it is from now on, because of this answer. */
	private void keep(ToolResult why, String hint) {
		kept.add(block);
		failedBlock = "one block could not be " + (places ? "placed: " : "dug: ") + why.reason();
		failedHint = hint;
	}

	/** Begins to walk along these places, or with none only to the middle of {@code place}. */
	private void walk(RoadGround ground, Pos place, List<Pos> route) {
		Goal end = Goal.at(route.isEmpty() ? place : route.getLast());
		running = Walking.along(player, ground, end, place, route, true);
		block = null;
	}

	/** The answer at the target, or on the way there when the call has gone on for long enough. */
	private ToolResult report(Pos place) {
		int left = progress.trip().left(place);
		Integer torches = aim.torches().placed();
		boolean open = progress.wasOpen(place, dug > 0 || placed > 0 || torches != null);
		boolean stopped = left > 0 && progress.windsUp();
		return ToolResult.ok(Kv.of("OK").put("pos", here()).put("left", left > 0 ? left : null).put("dug", dug > 0 ? dug : null)
			.put("placed", placed > 0 ? placed : null).put("torches", torches).put("stopped", stopped ? Matter.STOPPED : null)
			.quote("hint", stopped ? Matter.first("call make_path again with the same target") : open ? WAS_OPEN : null));
	}

	/** The answer when one small thing after another went wrong: why the last one did. */
	private ToolResult stuck(Pos place) {
		return ToolResult.error(ErrorCode.STUCK, "could not get on toward " + text(target()) + ": " + failure.reason() + soFar(place), CALL_AGAIN);
	}

	private ToolResult noWay(Pos place, RoadSearch.Result result) {
		if (result.failure() == RoadSearch.Failure.START_NOT_STANDABLE) return Walking.noStart(player, aim.tool(), soFar(place));
		String limit = result.failure() == RoadSearch.Failure.SEARCH_LIMIT ? " found within the search limit" : "";
		String obstacles = result.obstacles().stream().map(this::text).collect(Collectors.joining(", "));
		String hint = result.obstacles().contains(Obstacle.NO_BLOCKS) ? GET_BLOCKS : GO_ON_OTHERWISE;
		if (result.obstacles().contains(Obstacle.BREATH)) hint = Fumes.GOES_AWAY + "call make_path again with the same target; when that fails too, " + hint;
		String means = aim.places() ? " by walking, digging and placing" : " by walking and digging";
		return ToolResult.error(ErrorCode.NO_PATH, "no way to " + text(target()) + means + limit
			+ "; the nearest place it can get to is " + text(result.nearest()) + (obstacles.isEmpty() ? "" : "; what it left alone, not always in the way: " + obstacles)
			+ (failedBlock == null ? "" : "; " + failedBlock) + soFar(place), failedHint == null ? hint : failedHint);
	}

	/** What the call has done until now, to add to an error; nothing if that is nothing. */
	private String soFar(Pos place) {
		Integer torches = aim.torches().placed();
		if (dug + placed == 0 && torches == null && place.equals(progress.trip().origin())) return "";
		return "; you got as far as " + here() + (dug > 0 ? ", dug=" + dug : "") + (placed > 0 ? ", placed=" + placed : "")
			+ (torches != null ? ", torches=" + torches : "");
	}

	private String text(Obstacle obstacle) {
		return switch (obstacle) {
			case NOT_LOADED -> "blocks that are not loaded yet";
			case NOT_NATURAL -> "blocks that are not natural";
			case UNBREAKABLE -> "blocks that you cannot break";
			case FLUID -> "water or lava";
			case BREATH -> "dragon's breath";
			case LOOSE -> "loose blocks such as gravel";
			case NO_BLOCKS -> "places without a floor" + (aim.places() ? ", for which you carry too few blocks" : "");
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
