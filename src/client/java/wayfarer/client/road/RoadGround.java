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
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.Ground;
import wayfarer.core.road.Material;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The blocks the client knows, as somebody sees them who makes a road with what the player carries. One for each look at the world,
 * because how long a block takes changes with the tools and with effects on the player. Design choice: it leads around doors, open or not, so that
 * nothing is dug or placed at one. Cost: longer roads, and none that begins in a doorway. Client thread only.
 */
final class RoadGround implements Ground {
	private final LocalPlayer player;
	private final Grid grid;
	private final RoadAim aim;
	private final Predicate<Pos> kept;
	private final Set<Pos> own;
	private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
	/** What was found out about a block state before: to look through all that the player carries takes much longer than to read a block. */
	private final Map<BlockState, Material> known = new IdentityHashMap<>();
	private final int blocks;

	/**
	 * @param kept the places where nothing can be broken or placed, whatever is there
	 * @param own  where the road itself has placed blocks, which are not natural whatever they are of. Measured outside the game on saved terrain, with 64
	 *             of each of {@link FloorBlocks}: 5 of 2,987 roads could not be walked back, as many as with cobblestone alone, and 13 when these counted
	 *             as natural. Cost: a later call does not know of them.
	 */
	RoadGround(LocalPlayer player, RoadAim aim, Predicate<Pos> kept, Set<Pos> own) {
		this.player = player;
		this.aim = aim;
		this.kept = kept;
		this.own = own;
		grid = Walking.digging(player).withoutDoorways();
		blocks = !aim.places() ? 0 : FloorBlocks.ALL.stream().mapToInt(id -> Carried.toPlace(player, Carried.item(id))).sum();
	}

	@Override
	public Cell cell(int x, int y, int z) {
		return grid.cell(x, y, z);
	}

	@Override
	public boolean hurts(int x, int y, int z) {
		return grid.hurts(x, y, z);
	}

	@Override
	public Fumes breath() {
		return grid.breath();
	}

	@Override
	public boolean sparesHealth() {
		return grid.sparesHealth();
	}

	@Override
	public Material material(Pos p) {
		at.set(p.x(), p.y(), p.z());
		Material material = known.computeIfAbsent(player.level().getBlockState(at), this::material);
		if (kept.test(p) || BlockSurroundings.outside(player.level(), at)) {
			return new Material(material.natural(), material.falls(), material.fluid(), false, Material.UNBREAKABLE);
		}
		if (!own.contains(p)) return material;
		return new Material(false, material.falls(), material.fluid(), material.free(), material.breakTicks());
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
			Tools.ticks(player, state, at, aim.with().apply(state)).orElse(Material.UNBREAKABLE));
	}
}
