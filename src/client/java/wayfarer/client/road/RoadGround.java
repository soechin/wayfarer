package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import wayfarer.client.breaking.Tools;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.Ground;
import wayfarer.core.road.Material;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The blocks the client knows, as somebody sees them who makes a road with what the player carries. One for each look at the world,
 * because how long a block takes changes with the tools and with effects on the player. Design choice: it leads around doors, open or not, so that
 * nothing is dug or placed at one. Cost: longer roads, and none that begins in a doorway. Client thread only.
 */
final class RoadGround implements Ground {
	private final LocalPlayer player;
	private final Grid grid;
	private final RoadAim aim;
	private final Set<Pos> kept;
	private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
	/** What was found out about a block state before: to look through all that the player carries takes much longer than to read a block. */
	private final Map<BlockState, Material> known = new IdentityHashMap<>();
	private final int blocks;

	/** @param kept the places where nothing can be broken or placed, whatever is there */
	RoadGround(LocalPlayer player, RoadAim aim, Set<Pos> kept) {
		this.player = player;
		this.aim = aim;
		this.kept = kept;
		grid = Walking.around(player).withoutDoorways();
		blocks = !aim.places() ? 0 : FloorBlocks.ALL.stream().mapToInt(id -> Carried.count(player, Carried.item(id))).sum();
	}

	/**
	 * Why no road begins where the player is: in a doorway, or nowhere that {@code goto} could begin either.
	 *
	 * @param more what else to say, after the reason
	 */
	static ToolResult noStart(LocalPlayer player, String more) {
		Grid blocks = Walking.around(player);
		if (!blocks.standable(Walking.place(player, blocks))) return Walking.notStanding(player, more);
		return ToolResult.error(ErrorCode.NO_PATH, "you are in a doorway, and make_path leads around doors" + more, "leave it with goto first");
	}

	@Override
	public Cell cell(int x, int y, int z) {
		return grid.cell(x, y, z);
	}

	@Override
	public Material material(Pos p) {
		at.set(p.x(), p.y(), p.z());
		Material material = known.computeIfAbsent(player.level().getBlockState(at), this::material);
		return kept.contains(p) ? new Material(material.natural(), material.falls(), material.fluid(), false, Material.UNBREAKABLE) : material;
	}

	@Override
	public int blocks() {
		return blocks;
	}

	private Material material(BlockState state) {
		FluidState fluid = state.getFluidState();
		// Without a collision, so not several layers of snow, which vanilla replaces only with more snow.
		boolean free = state.canBeReplaced() && state.getCollisionShape(player.level(), at).isEmpty() && (fluid.isEmpty() || fluid.isSource());
		return new Material(aim.natural().test(state), BlockSurroundings.falls(state), !fluid.isEmpty(), free,
			Tools.ticks(player, state, at).orElse(Material.UNBREAKABLE));
	}
}
