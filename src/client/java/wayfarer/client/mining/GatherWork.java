package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.building.DugItems;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.mining.GatherReport;
import wayfarer.core.mining.GatherRules;
import wayfarer.core.mining.MineReport;
import wayfarer.core.mining.Stop;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Gathering one kind of ground or rock around the place where the call began, see {@link GatherRules}. The player digs only what they see, and nothing
 * to get at it; what is behind shows once that is gone. They never dig lower than they stand, so the floor stays whole.
 */
final class GatherWork extends MiningSteps {
	private final Block kind;
	private final String id;
	/** The ids of the blocks to take. */
	private final Set<String> kinds;
	/** Where the call began. */
	private final Pos from;
	private final Access access;
	private final Gathering gathering;
	private int mined;
	/** The nearest place too far from there from which the player gets at more, as the last search has met it, or null. */
	private Pos beyond;

	GatherWork(LocalPlayer player, Block kind, Pos from) {
		super(player);
		this.kind = kind;
		this.from = from;
		id = BlockSurroundings.id(kind.defaultBlockState());
		kinds = GatherRules.alike(id);
		access = new Access(player, _ -> false);
		int far = GatherRules.NEAR + reach();
		gathering = new Gathering(player, _ -> true, List.of(from.offset(-far, -far, -far), from.offset(far, far, far)));
		gathering.leaveOthers(Set.of());
	}

	private int reach() {
		return Mth.ceil(player.blockInteractionRange());
	}

	/** Whether the inventory has room for what one block drops. */
	boolean hasRoom() {
		Optional<String> drop = DugItems.of(id);
		return drop.isPresent() ? gathering.hasRoom(drop.get()) : gathering.hasRoomForAny();
	}

	@Override
	public String doing() {
		return "mining " + id;
	}

	@Override
	public Phrase title() {
		return HudText.MINING.of(Names.of(kind));
	}

	@Override
	public String howFar() {
		return mined + "/" + GatherRules.MOST;
	}

	@Override
	Pos middle() {
		return from;
	}

	@Override
	boolean goOn(Grid grid, Pos place) {
		boolean more = mined < GatherRules.MOST;
		if (more && stop == null) stop = progress.stop(Tools.outcome(player, kind.defaultBlockState(), player.blockPosition()), hasRoom());
		more &= stop == null;
		return more && dig(place) || fetch(grid, place) || more && approach(grid, place);
	}

	/** Begins to dig the nearest block that the player gets at from where they are; answers whether there is one. */
	private boolean dig(Pos place) {
		Vec3 eye = player.position().add(0, player.getEyeHeight(Pose.STANDING), 0);
		Iterator<Pos> blocks = inReach(eye, place, player.blockInteractionRange()).iterator();
		while (blocks.hasNext()) {
			Pos block = blocks.next();
			BlockPos pos = BlockSurroundings.at(block);
			OptionalInt ticks = Tools.ticks(player, player.level().getBlockState(pos), pos);
			if (!progress.hasTimeFor(ticks.orElse(0))) return true;
			Ready ready = NaturalDigging.ready(player, pos, NaturalDigging::isNatural);
			if (ready.action() == null) {
				attempts.failed(block, place, ready.answer().reason());
				continue;
			}
			wanted = null;
			begin(ready, result -> dug(block, place, result));
			return true;
		}
		return false;
	}

	private void dug(Pos block, Pos place, ToolResult result) {
		if (result.ok()) {
			mined++;
			progress.worked();
			gathering.expect();
			return;
		}
		attempts.failed(block, place, result.reason());
		// Whatever is not allowed is known before anything is tried.
		if (result.code() == ErrorCode.NOT_BROKEN) progress.failed();
	}

	/**
	 * The blocks that the player may take and sees from there, the nearest first.
	 *
	 * @param place where they stand
	 * @param aside how far away the blocks can be, seen from above
	 */
	private Stream<Pos> inReach(Vec3 eye, Pos place, double aside) {
		int far = Mth.ceil(aside);
		return BlockPos.betweenClosedStream(place.x() - far, place.y(), place.z() - far, place.x() + far, place.y() + reach() + 1, place.z() + far)
			.filter(at -> kinds.contains(BlockSurroundings.id(player.level().getBlockState(at)))).map(BlockSurroundings::pos)
			.filter(pos -> pos.distance(place) <= aside && attempts.mayTry(pos, place) && !trail.contains(pos) && mayTake(pos))
			.sorted(Comparator.comparingDouble(pos -> BlockSurroundings.at(pos).distToCenterSqr(eye)))
			.filter(pos -> access.toDig(eye, pos, place.down(1)) != null);
	}

	/** Whether the block shows on a side, and has neither water or lava beside it nor anything that may be built. */
	private boolean mayTake(Pos pos) {
		boolean shows = false;
		for (Direction side : Direction.values()) {
			BlockPos at = BlockSurroundings.at(pos).relative(side);
			BlockState beside = player.level().getBlockState(at);
			if (!beside.getFluidState().isEmpty() || !beside.isAir() && !NaturalDigging.isNatural(beside)) return false;
			shows |= !Block.isShapeFullBlock(beside.getShape(player.level(), at));
		}
		return shows;
	}

	/** Waits for what has dropped, or goes to where it lies; answers whether there is anything to do for it. */
	private boolean fetch(Grid grid, Pos place) {
		if (gathering.waits()) return true;
		ItemEntity item = gathering.next();
		if (item == null) return false;
		PathFinder.Result route = access.way(grid, place, item);
		if (route.found()) {
			gathering.goesFor(item);
			goFor(grid, place, route, access, item);
		} else {
			gathering.findsNoWay(item);
		}
		return true;
	}

	/** Goes to the nearest place near where the call began from which the player gets at more; answers whether there is one. */
	private boolean approach(Grid grid, Pos place) {
		if (!PlayerMotion.of(player).isInside(place)) {
			walk(grid, place, List.of());
			return true;
		}
		missed(place);
		beyond = null;
		PathFinder.Result route = PathFinder.search(grid, place, new Around(from, GatherRules.NEAR, p -> isRight(grid, p)), PathFinder.MAX_VISITED);
		if (!route.found()) {
			stop = Stop.NONE_NEAR;
			return false;
		}
		wanted = from(grid, end(place, route.steps()));
		walk(grid, place, route.steps());
		return true;
	}

	/** Whether to go to that place for more. Takes note of the first one that would do but is too far away. */
	private boolean isRight(Grid grid, Pos place) {
		boolean near = place.straight(from) <= GatherRules.NEAR;
		if (!near && beyond != null || from(grid, place) == null) return false;
		if (!near) beyond = place;
		return near;
	}

	/** The nearest block that the player gets at from right beside it in that place, so that what it drops comes to them, or null. */
	private Pos from(Grid grid, Pos place) {
		Vec3 eye = access.eyes(grid, place, 0);
		return inReach(eye, place, Access.BESIDE).filter(pos -> access.reaches(eye, pos)).findFirst().orElse(null);
	}

	@Override
	ToolResult report() {
		return new GatherReport(id, mined).told(mined < GatherRules.MOST ? stop : null,
			new MineReport.Scene(BlockSurroundings.pos(player.blockPosition()), null, gathering.got(), gathering.lying()), stop == Stop.NONE_NEAR ? beyond : null);
	}

	@Override
	ToolResult addTo(ToolResult error) {
		return new GatherReport(id, mined).addTo(error);
	}
}
