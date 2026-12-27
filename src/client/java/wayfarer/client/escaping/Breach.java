package wayfarer.client.escaping;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Action;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.escaping.DugEdge;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Digs into the edge of the lava where it is too high to climb: swims there, and digs each block as soon as it is in reach. The rules are those for
 * every block that the player breaks. Client thread only.
 */
final class Breach implements Action {
	private final LocalPlayer player;
	private final Predicate<BlockState> mayGo;
	private final List<BlockPos> blocks;
	private final Action swim;
	/** Breaks one of the blocks, or null while they swim. */
	private Action digging;

	private Breach(LocalPlayer player, Predicate<BlockState> mayGo, List<BlockPos> blocks, Action swim) {
		this.player = player;
		this.mayGo = mayGo;
		this.blocks = blocks;
		this.swim = swim;
	}

	/**
	 * The one that takes the least time from where the player swims, or null if there is none. Design choice: what the world itself makes goes first, and
	 * what somebody has built only where nothing else gets the player out. Cost: a hole in a wall, but who dies in lava loses all that they
	 * carry. What holds things, such as a chest, stays, because these would burn.
	 */
	static Breach of(LocalPlayer player) {
		if (!player.mayBuild()) return null;
		Breach natural = through(player, NaturalDigging::isNatural);
		return natural != null ? natural : through(player, state -> !state.hasBlockEntity());
	}

	private static Breach through(LocalPlayer player, Predicate<BlockState> mayGo) {
		Grid grid = Shore.inLava(player);
		Pos place = Walking.place(player, grid);
		if (!grid.swims(place)) return null;
		DugEdge dug = new DugEdge(grid, place, at -> ticks(player, BlockSurroundings.at(at), mayGo));
		PathFinder.Result way = PathFinder.ashore(dug, place);
		if (!way.found()) return null;
		List<BlockPos> blocks = dug.blocks(place, way.steps()).stream().map(BlockSurroundings::at).toList();
		return new Breach(player, mayGo, blocks, Walking.along(player, dug, Goal.at(way.steps().getLast()), place, way.steps(), false));
	}

	/** How long a block takes, or NaN if it has to stay. */
	private static double ticks(LocalPlayer player, BlockPos pos, Predicate<BlockState> mayGo) {
		BlockState state = player.level().getBlockState(pos);
		boolean may = mayGo.test(state) && !BlockSurroundings.nothing(player.level(), pos) && NaturalDigging.staysWith(player, pos, mayGo) == null
			&& BlockSurroundings.mayBreak(player, pos, true);
		return may ? Tools.ticks(player, state, pos).stream().asDoubleStream().findFirst().orElse(Double.NaN) : Double.NaN;
	}

	@Override
	public String doing() {
		return "digging a way out of lava";
	}

	@Override
	public Phrase title() {
		return HudText.LEAVING_LAVA.of();
	}

	@Override
	public Work work() {
		return new Work(left().stream().map(BlockSurroundings::pos).toList(), List.of(), null, List.of());
	}

	@Override
	public ClientInput input() {
		return digging == null ? swim.input() : digging.input();
	}

	@Override
	public int maxTicks() {
		return Integer.MAX_VALUE;
	}

	/** Those that are still there, or there again, such as gravel that has come down. */
	private List<BlockPos> left() {
		return blocks.stream().filter(pos -> !BlockSurroundings.nothing(player.level(), pos)).toList();
	}

	@Override
	public ToolResult tick() {
		if (digging == null) {
			List<BlockPos> left = left();
			if (left.isEmpty()) return ToolResult.ok("OK");
			digging = left.stream().map(pos -> NaturalDigging.ready(player, pos, mayGo).action()).filter(Objects::nonNull).findFirst().orElse(null);
			if (digging == null) return swim.tick();
		}
		ToolResult result = digging.tick();
		if (result == null) return null;
		digging = null;
		return result.ok() ? null : result;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return (digging == null ? swim : digging).interrupted(why);
	}

	/** How many of the blocks are gone. */
	int dug() {
		return blocks.size() - left().size();
	}
}
