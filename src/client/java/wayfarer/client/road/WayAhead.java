package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import wayfarer.client.nav.Walking;
import wayfarer.client.switching.Switches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.going.Door;
import wayfarer.core.going.Lift;
import wayfarer.core.going.PartWay;
import wayfarer.core.going.Route;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;

import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What a player who wants to go somewhere finds when they look at the world.
 *
 * @param route the way, or null if there is none
 * @param none  the answer in that case; otherwise null
 */
public record WayAhead(Route route, ToolResult none) {
	/**
	 * The way to a goal, or a part of it when that is far away, or up to a safer place before it.
	 *
	 * @param anyway whether it may end where whoever slips dies
	 */
	public static WayAhead find(LocalPlayer player, Goal goal, boolean anyway, RouteSearch search) {
		LevelGrid blocks = LevelGrid.climbing(player);
		Grid grid = Walking.around(player, blocks);
		Pos start = Walking.place(player, grid);
		Function<Pos, Door> doors = closedDoors(player.level(), blocks);
		Lift lift = Lifting.of(player, grid);
		Function<Goal, RouteSearch.Found> find = end -> search.find(grid, doors, lift, start, end);
		RouteSearch.Found found = search.findPart(grid, doors, lift, start, goal, anyway);
		if (found.route() != null) return new WayAhead(found.route(), null);
		if (found.result().found()) return new WayAhead(null, PartWay.refusal(grid, found.result().steps().getLast()));
		ToolResult none = none(player, start, goal, found, find, search.otherwise(goal));
		return new WayAhead(null, search.withReasons(anyway || found.there() != null ? none : PartWay.withNearest(none, grid, start, found.result().nearest())));
	}

	/**
	 * The answer when there is none. {@link Walking#noPath} knows of no closed doors. As there, a height at which nobody can stand gets the same
	 * answer as any height, when the player cannot walk to any.
	 *
	 * @param otherwise as for {@link Walking#noPath}
	 */
	private static ToolResult none(LocalPlayer player, Pos start, Goal goal, RouteSearch.Found found, Function<Goal, RouteSearch.Found> find,
			String otherwise) {
		if (found.there() != null) return found.there().noTarget(Walking.text(goal));
		Goal anyHeight = new Goal(goal.x(), null, goal.z());
		RouteSearch.Found other = found.result().failure() == PathFinder.Failure.GOAL_NOT_STANDABLE ? find.apply(anyHeight) : found;
		return other.there() != null ? other.there().noTarget(Walking.text(anyHeight))
			: Walking.noPath(player, start, goal, found.result(), _ -> other.result(), otherwise);
	}

	/** Tells the closed door that has a half in a place, or the closed trapdoor there, or null. */
	public static Function<Pos, Door> closedDoors(Level level, LevelGrid blocks) {
		return half -> closedDoor(level, blocks, BlockSurroundings.at(half));
	}

	/** The closed door that has a half there, or the closed trapdoor, or null. Whoever swims through one with water in it has nothing to climb. */
	private static Door closedDoor(Level level, LevelGrid blocks, BlockPos half) {
		BlockState state = level.getBlockState(half);
		boolean hatch = state.getBlock() instanceof TrapDoorBlock && state.getFluidState().isEmpty();
		if (!hatch && !(state.getBlock() instanceof DoorBlock)) return null;
		SwitchRules.Block door = Switches.read(state, half);
		if (door.state().equals(SwitchRules.OPEN)) return null;
		if (hatch) {
			return new Door(BlockSurroundings.pos(half), door.id(), blocks.cell(state, half), blocks.cell(Switches.clicked(state), half), door.byHand(), Set.of(),
				holds(level, half));
		}
		BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? half.below() : half;
		return new Door(BlockSurroundings.pos(lower), door.id(), blocks.cell(state, half), blocks.cell(Switches.clicked(state), half), door.byHand(), plates(level, lower),
			holds(level, lower));
	}

	/**
	 * The pressure plates beside the lower half of a door. Vanilla: a plate powers what is beside it as long as somebody stands on it, and looks
	 * every 20 ticks whether they still do ({@code BasePressurePlateBlock.getPressedTime}). Measured: 8 to 10 ticks after it has gone down, the
	 * player is past the leaf, straight on or with a turn on the plate (24 walks). Design choice: not those of iron and gold
	 * ({@code WeightedPressurePlateBlock}), which look every 10 ticks, so that the door could close in front of the player. Cost: an iron door
	 * with one of them is a wall.
	 */
	private static Set<Pos> plates(Level level, BlockPos lower) {
		return Direction.Plane.HORIZONTAL.stream().map(lower::relative).filter(at -> level.getBlockState(at).getBlock() instanceof PressurePlateBlock)
			.map(BlockSurroundings::pos).collect(Collectors.toSet());
	}

	/** What would come off or down when the door with this lower half, or this trapdoor, opens or closes, such as {@code wall_torch at 1,2,3}, or null. */
	static String holds(Level level, BlockPos lower) {
		return Stream.of(lower, lower.above()).filter(half -> isDoor(level.getBlockState(half).getBlock(), half.equals(lower)))
			.flatMap(half -> BlockSurroundings.goesWith(level, half, Switches.clicked(level.getBlockState(half))).stream())
			.findFirst().map(at -> BlockSurroundings.name(level, at)).orElse(null);
	}

	private static boolean isDoor(Block block, boolean lower) {
		return block instanceof DoorBlock || lower && block instanceof TrapDoorBlock;
	}
}
