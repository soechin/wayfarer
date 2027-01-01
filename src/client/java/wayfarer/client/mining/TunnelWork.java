package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.road.RoadAim;
import wayfarer.client.road.RoadMaking;
import wayfarer.client.road.Torches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Names;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Tools;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.building.DugItems;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.mining.Amount;
import wayfarer.core.mining.Face;
import wayfarer.core.mining.GatherReport;
import wayfarer.core.mining.GatherRules;
import wayfarer.core.mining.MineReport;
import wayfarer.core.mining.Rock;
import wayfarer.core.mining.Stop;
import wayfarer.core.mining.Tunnel;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Digging a {@link Tunnel} to get one kind of ground or rock, see {@link GatherRules}: on from the end of the last one for that kind, or else a new one at
 * the best {@link Face}. Where a tunnel cannot go on, another one begins, which can lead off from it to a side. The stairs down to one are a road.
 */
final class TunnelWork extends MiningSteps {
	private final Block kind;
	private final String id;
	private final int count;
	/** With what the AI wants the blocks that count to be dug. Everything else the player digs with what they choose. */
	private final ToolWish wish;
	/** The blocks that count. */
	private final Set<Block> kinds;
	private final Access access;
	private final Gathering gathering;
	private final Torches torches;
	private final Consumer<Tunnel> ended;
	/** Around all the blocks that the player has dug or is about to dig. */
	private AABB dug;
	/** The one that the player digs, or null while there is none. */
	private Tunnel tunnel;
	private int mined;
	/** The nearest place too far away from which the player gets at more, or null. */
	private Pos beyond;

	/**
	 * @param last  the tunnel to go on with if they get to its end, or null
	 * @param ended is told at the end which one the next call goes on with, or null
	 */
	TunnelWork(LocalPlayer player, Block kind, int count, ToolWish wish, Tunnel last, Consumer<Tunnel> ended) {
		super(player);
		this.kind = kind;
		this.count = count;
		this.wish = wish;
		this.ended = ended;
		id = BlockSurroundings.id(kind.defaultBlockState());
		kinds = GatherRules.alike(id).stream().map(BlockSurroundings::block).collect(Collectors.toSet());
		access = new Access(player, _ -> false);
		torches = new Torches(player);
		dug = new AABB(player.blockPosition());
		gathering = new Gathering(player, () -> ItemsAround.area(dug), _ -> true);
		gathering.leaveOthers(Set.of());
		tunnel = last != null && isInReach(last.end()) ? last : null;
	}

	/** Whether the player gets to the end of an earlier tunnel. Design choice: from as far away as to ore. Cost: from farther away another one begins. */
	private boolean isInReach(Pos end) {
		Grid grid = around(player);
		Pos place = Walking.place(player, grid);
		return place.distance(end) <= PathFinder.MAX_DISTANCE && wayTo(grid, place, end).found();
	}

	/** Whether the inventory has room for what one block drops, which with silk touch is the block itself. */
	boolean hasRoom() {
		boolean itself = Tools.hasSilkTouch(player, kind.defaultBlockState(), player.blockPosition(), wish);
		Optional<String> drop = itself ? Optional.of(id) : DugItems.of(id);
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
		return mined + "/" + count;
	}

	@Override
	protected Pos middle() {
		return tunnel == null ? BlockSurroundings.pos(player.blockPosition()) : tunnel.end();
	}

	@Override
	protected boolean goOn(Grid grid, Pos place) {
		Rock rock = new NaturalRock(player, grid, kinds, pos -> trail.contains(pos) || !attempts.isOpen(pos));
		if (tunnel != null && tunnel.begun() && tunnel.isThrough(rock)) tunnel = tunnel.next();
		if (tunnel != null && !tunnel.goesOn(rock)) tunnel = null;
		boolean more = stop == null && !isEnough(tunnel != null && tunnel.begun());
		if (more) stop = progress.stop(Tools.outcome(player, kind.defaultBlockState(), player.blockPosition(), wish), hasRoom());
		more &= stop == null;
		return more && (light(place) || dig(rock, place)) || fetch(grid, place, access, gathering) || more && approach(rock, grid, place);
	}

	/** @param begun whether something is left of what the player has begun with */
	private boolean isEnough(boolean begun) {
		return !Amount.goesOn(mined, count, Tools.isMadeFor(player, kind.defaultBlockState(), player.blockPosition(), wish), begun);
	}

	/** Begins to put up a torch if the place needs one; answers whether it does. */
	private boolean light(Pos place) {
		Ready torch = torches.ready(place);
		if (torch == null) return false;
		begin(torch, torches::ended);
		return true;
	}

	/** Begins to dig the nearest block of the next row that the player gets at from where they are; answers whether there is one. */
	private boolean dig(Rock rock, Pos place) {
		if (tunnel == null) return false;
		covers(tunnel.row().stream());
		Vec3 eye = player.position().add(0, player.getEyeHeight(Pose.STANDING), 0);
		for (Pos block : inReach(rock, eye, place).toList()) {
			BlockPos pos = BlockSurroundings.at(block);
			BlockState state = player.level().getBlockState(pos);
			if (!progress.hasTimeFor(Tools.ticks(player, state, pos, with(state)).orElse(0))) return true;
			Ready ready = NaturalDigging.ready(player, pos, NaturalDigging::isNatural, with(state));
			if (ready.action() == null) {
				attempts.failed(block, place, ready.answer().reason());
				continue;
			}
			wanted = null;
			begin(ready, result -> dug(block, place, state, result));
			return true;
		}
		return false;
	}

	private void dug(Pos block, Pos place, BlockState state, ToolResult result) {
		if (result.ok()) {
			tunnel = tunnel.begin();
			counts(state);
			return;
		}
		attempts.failed(block, place, result.reason());
		// Whatever is not allowed is known before anything is tried.
		if (result.code() == ErrorCode.NOT_BROKEN) progress.failed();
	}

	private ToolWish with(BlockState state) {
		return kinds.contains(state.getBlock()) ? wish : wish.forTheRest();
	}

	/** Takes note of a block that is gone. */
	private void counts(BlockState state) {
		if (kinds.contains(state.getBlock())) mined++;
		progress.worked();
		gathering.expect();
	}

	/** Picks up what drops there from now on, but not what lies there already. */
	private void covers(Stream<Pos> blocks) {
		Set<Integer> known = gathering.numbers();
		dug = blocks.map(pos -> new AABB(BlockSurroundings.at(pos))).reduce(dug, AABB::minmax);
		gathering.leaveOthers(known);
	}

	/** The blocks of the next row that the player sees from there and that are right beside them, so that what these drop comes to them, the nearest first. */
	private Stream<Pos> inReach(Rock rock, Vec3 eye, Pos place) {
		return tunnel.row().stream().filter(pos -> pos.distance(place) <= Access.BESIDE && rock.spot(pos) != Rock.Spot.FREE && attempts.mayTry(pos, place))
			.sorted(Comparator.comparingDouble(pos -> BlockSurroundings.at(pos).distToCenterSqr(eye)))
			.filter(pos -> access.toDig(eye, pos, place.down(1)) != null);
	}

	/** Goes to where the player digs the next row, or to where a tunnel can begin; answers whether there is such a place. */
	private boolean approach(Rock rock, Grid grid, Pos place) {
		if (!PlayerMotion.of(player).isInside(place)) {
			walk(grid, place, List.of());
			return true;
		}
		missed(place);
		if (tunnel == null) return beginOne(rock, grid, place);
		PathFinder.Result route = access.way(grid, place, tunnel.end(), p -> from(rock, grid, p) != null);
		if (route.found()) {
			wanted = from(rock, grid, end(place, route.steps()));
			walk(grid, place, route.steps());
		} else {
			giveUp(tunnel, "no way leads to where you could dig it");
			tunnel = null;
		}
		return true;
	}

	/** The nearest block of the next row that the player gets at from the middle of that place, or null. */
	private Pos from(Rock rock, Grid grid, Pos place) {
		return place.distance(tunnel.end()) > Access.BESIDE ? null : inReach(rock, access.eyes(grid, place, 0), place).findFirst().orElse(null);
	}

	private void giveUp(Tunnel other, String why) {
		other.row().forEach(block -> attempts.giveUp(block, why));
	}

	/** Goes to the best place to begin a tunnel, and digs the stairs down to it if it needs any; answers whether there is such a place. */
	private boolean beginOne(Rock rock, Grid grid, Pos place) {
		Map<Pos, Double> all = Region.around(grid, place, PathFinder.MAX_VISITED).ticks();
		Map<Pos, Double> near = new LinkedHashMap<>(all);
		near.keySet().removeIf(p -> p.straight(place) > GatherRules.NEAR);
		Face face = Face.find(near, GatherRules.NEAR, rock);
		if (face == null) {
			stop = Stop.NONE_NEAR;
			// One stair, for what is level with the ground.
			Face far = Face.find(all, 1, rock);
			beyond = far == null ? null : far.from();
			return false;
		}
		Tunnel next = face.tunnel();
		if (!place.equals(face.from())) {
			walk(grid, place, wayTo(grid, place, face.from()).steps());
		} else if (place.equals(next.end())) {
			tunnel = next;
		} else {
			digStairs(place, next);
		}
		return true;
	}

	/** Digs the stairs down to the beginning of a tunnel. They are a whole as well, so that the next call finds it. */
	private void digStairs(Pos place, Tunnel next) {
		covers(Stream.of(place, next.end()));
		Set<Pos> kept = Set.copyOf(trail);
		RoadAim aim = new RoadAim("mine", false, state -> NaturalRock.mayDig(player, state, with(state)), kept::contains, torches,
			() -> isEnough(true) || !progress.hasTimeFor(0), _ -> false, this::counts, this::with);
		begin(RoadMaking.toward(player, next.end(), aim), result -> {
			if (!result.ok()) {
				progress.failed();
				giveUp(next, result.reason());
			} else if (Walking.place(player, around(player)).equals(next.end())) {
				tunnel = next;
			}
		});
	}

	@Override
	protected ToolResult report() {
		BlockPos pos = player.blockPosition();
		String slow = Amount.slow(Tools.missing(player, kind.defaultBlockState(), pos, wish));
		return end().told(stop, new MineReport.Scene(BlockSurroundings.pos(pos), torches.placed(), slow, gathering.got(), gathering.lying()), beyond);
	}

	@Override
	protected ToolResult addTo(ToolResult error) {
		return end().addTo(error);
	}

	private GatherReport end() {
		ended.accept(tunnel);
		return new GatherReport(id, count, mined);
	}
}
