package wayfarer.client.going;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import wayfarer.client.nav.Walking;
import wayfarer.client.switching.Switches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.going.Door;
import wayfarer.core.going.Route;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;

import java.util.function.Function;
import java.util.stream.Stream;

/**
 * What a player who wants to go somewhere finds when they look at the world.
 *
 * @param route the way, or null if there is none
 * @param none  the answer in that case; otherwise null
 */
record WayAhead(Route route, ToolResult none) {
	static WayAhead find(LocalPlayer player, Goal goal, RouteSearch search) {
		LevelGrid blocks = new LevelGrid(Minecraft.getInstance().level);
		Grid grid = Walking.around(player, blocks);
		Pos start = Walking.place(player, grid);
		Function<Pos, Door> doors = half -> closedDoor(player.level(), blocks, new BlockPos(half.x(), half.y(), half.z()));
		Function<Goal, RouteSearch.Found> find = end -> search.find(grid, doors, start, end);
		RouteSearch.Found found = find.apply(goal);
		if (found.route() != null) return new WayAhead(found.route(), null);
		return new WayAhead(null, search.withDoors(none(player, start, goal, found, find)));
	}

	/**
	 * The answer when there is none. {@link Walking#noPath} knows of no closed doors. As there, a height at which nobody can stand gets the same
	 * answer as any height, when the player cannot walk to any.
	 */
	private static ToolResult none(LocalPlayer player, Pos start, Goal goal, RouteSearch.Found found, Function<Goal, RouteSearch.Found> find) {
		if (found.there() != null) return found.there().noTarget(Walking.text(goal));
		Goal anyHeight = new Goal(goal.x(), null, goal.z());
		RouteSearch.Found other = found.result().failure() == PathFinder.Failure.GOAL_NOT_STANDABLE ? find.apply(anyHeight) : found;
		return other.there() != null ? other.there().noTarget(Walking.text(anyHeight))
			: Walking.noPath(player, start, goal, found.result(), _ -> other.result());
	}

	/** The closed door that has a half there, or null. */
	private static Door closedDoor(Level level, LevelGrid blocks, BlockPos half) {
		BlockState state = level.getBlockState(half);
		SwitchRules.Block door = Switches.read(state, half);
		if (door == null || door.state().equals(SwitchRules.OPEN)) return null;
		BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? half.below() : half;
		return new Door(new Pos(lower.getX(), lower.getY(), lower.getZ()), door.id(), blocks.cell(state, half),
			blocks.cell(Switches.clicked(state), half), door.byHand(), holds(level, lower));
	}

	/** What would come off or down when the door with this lower half opens or closes, such as {@code wall_torch at 1,2,3}, or null. */
	static String holds(Level level, BlockPos lower) {
		return Stream.of(lower, lower.above()).filter(half -> level.getBlockState(half).getBlock() instanceof DoorBlock)
			.flatMap(half -> BlockSurroundings.goesWith(level, half, Switches.clicked(level.getBlockState(half))).stream())
			.findFirst().map(at -> BlockSurroundings.name(level, at)).orElse(null);
	}
}
