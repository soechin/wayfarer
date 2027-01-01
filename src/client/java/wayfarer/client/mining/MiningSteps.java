package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.breaking.Tools;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.OffLeaves;
import wayfarer.client.road.SmallSteps;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.mining.MineProgress;
import wayfarer.core.mining.Stop;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;

import java.util.HashSet;
import java.util.Set;

/** Mining, which is made of {@link SmallSteps}. What comes next is up to each kind of it. Client thread only. */
abstract class MiningSteps extends SmallSteps {
	final MineProgress progress;
	/** The blocks on which the player has stood, and those that they have put back. They stay, so that the way back does. */
	final Set<Pos> trail = new HashSet<>();
	/** Why no further block is begun, or null. */
	Stop stop;

	MiningSteps(LocalPlayer player) {
		this(player, new MineProgress());
	}

	private MiningSteps(LocalPlayer player, MineProgress progress) {
		super(player, progress, ErrorCode.NOT_MINED);
		this.progress = progress;
	}

	/**
	 * The blocks that the client knows, for one who walks around while mining. Design choice: they lead only where the player can walk back, so never further
	 * down than a jump gets them up again, around doors, and {@link OffLeaves}. Cost: what can only be reached over those counts as out of reach. Whoever got
	 * into water gets out of it wherever they can.
	 */
	static Grid around(LocalPlayer player) {
		return new OffLeaves(player, Walking.sneaking(player).withoutDoorways().andBack());
	}

	@Override
	protected final Grid around() {
		return around(player);
	}

	@Override
	protected final void timeIsUp() {
		if (stop == null) stop = Stop.TIME_UP;
	}

	@Override
	protected final void isStuck() {
		stop = Stop.STUCK;
	}

	@Override
	public final boolean spares(ItemStack stack) {
		return !Tools.isTool(stack);
	}

	@Override
	public final int maxTicks() {
		return MineProgress.MAX_TICKS;
	}

	@Override
	public final ToolResult tick() {
		if (player.onGround()) trail.add(BlockSurroundings.pos(player.getOnPos()));
		return super.tick();
	}

	/** The way to that very place. */
	static PathFinder.Result wayTo(Grid grid, Pos place, Pos to) {
		return PathFinder.search(grid, place, new Around(to, 0, to::equals), PathFinder.MAX_VISITED);
	}

	/** Takes note that the player has not got at the block for which they walked to this place, if they did. */
	final void missed(Pos place) {
		missed(place, "to mine it");
	}
}
