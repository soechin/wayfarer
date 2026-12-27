package wayfarer.client.mining;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.road.OffLeaves;
import wayfarer.client.road.Pillar;
import wayfarer.client.road.RoadAim;
import wayfarer.client.road.RoadBlocks;
import wayfarer.client.road.RoadMaking;
import wayfarer.client.road.Torches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Names;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.MineProgress;
import wayfarer.core.mining.MineReport;
import wayfarer.core.mining.MineRules;
import wayfarer.core.mining.Stop;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Mining a vein or felling a tree. Like a road, it is made of small things: again and again the player digs one block, walks to a place, places a block
 * under their feet, puts up a torch, or waits for what has dropped, and then looks at the world as it is by then.
 */
final class MineWork implements Action {
	/** Design choice: a vein to which two roads were not found is left. Cost: a third one could have led to another part of it. */
	private static final int MAX_ROADS = 2;

	private final LocalPlayer player;
	private final Lode lode;
	private final Phrase name;
	/** All blocks that there were at first, the named one first. */
	private final List<Pos> vein;
	private final MineProgress progress = new MineProgress();
	private final Attempts attempts = new Attempts();
	/** The blocks that another call would leave for the same reason. */
	private final Set<Pos> hopeless = new HashSet<>();
	private final InTheWay inTheWay;
	private final Access access;
	private final Gathering gathering;
	private final Pillar pillar;
	private final Torches torches;
	private final SmallThings doing = new SmallThings();
	/** Whether the player is walking. */
	private boolean walks;
	/** Why no further block is begun, or null. */
	private Stop stop;
	/** The block for which the player has walked to where they are, or null. */
	private Pos wanted;
	/** Where to begin a pillar, or null. */
	private Pos base;
	/**
	 * Where no block is placed for one any more: it was not possible, or the player has been on top of that block until there was nothing more to dig. What
	 * still seems to be in reach from up there is hidden by the pillar itself.
	 */
	private final Set<Pos> done = new HashSet<>();
	/** The blocks on which the player has stood, and those that they have put back. They stay, so that the way back does. */
	private final Set<Pos> trail = new HashSet<>();
	/** Ore on which somebody could stand when the call began: a part of the way that an earlier one has left, or of the floor of a cave. */
	private final Set<Pos> floors;
	/** Where a block to walk on was that this work has dug. The roads that it makes are ways of their own, and stay as they are. */
	private final Holes holes;
	private int failedRoads;
	private int unsettled;
	private final Consumer<List<Pos>> ended;

	/** @param ended is told at the end which blocks are still there, those that the player has put back for a pillar as well */
	MineWork(LocalPlayer player, Lode lode, List<Pos> vein, Consumer<List<Pos>> ended) {
		this.player = player;
		this.lode = lode;
		this.vein = vein;
		this.ended = ended;
		name = Names.of(player.level().getBlockState(BlockSurroundings.at(vein.getFirst())));
		Grid grid = around(player);
		floors = lode.tree() ? Set.of() : vein.stream().filter(pos -> grid.standable(pos.up(1))).collect(Collectors.toSet());
		inTheWay = new InTheWay(player, lode);
		access = new Access(player, this::mayDig);
		holes = new Holes(player, access);
		gathering = new Gathering(player, lode::gives, vein);
		pillar = new Pillar(player, new HelperBlocks(Stream.concat(FloorBlocks.ALL.stream(), Stream.of(lode.drop())).toList(),
			id -> Carried.toPlace(player, Carried.item(id))));
		torches = new Torches(player);
	}

	/**
	 * The blocks that the client knows, for one who walks around a vein or a tree. Design choice: they lead only where the player can walk back, so never further
	 * down than a jump gets them up again, around doors, and {@link OffLeaves}. Cost: what can only be reached over those counts as out of reach. Whoever got
	 * into water gets out of it wherever they can.
	 */
	static Grid around(LocalPlayer player) {
		return new OffLeaves(player, Walking.around(player).withoutDoorways().andBack());
	}

	/** Whether the inventory has room for what one block drops. */
	boolean hasRoom() {
		return gathering.hasRoom(lode.drop());
	}

	@Override
	public String doing() {
		return "mining " + lode.name() + " at " + BlockSurroundings.text(BlockSurroundings.at(vein.getFirst()));
	}

	@Override
	public Phrase title() {
		return HudText.MINING.of(name);
	}

	@Override
	public Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public String howFar() {
		return vein.size() - left().size() + "/" + vein.size();
	}

	@Override
	public Work work() {
		return doing.running() == null ? null : doing.running().work();
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return MineProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		if (player.onGround()) trail.add(BlockSurroundings.pos(player.getOnPos()));
		if (doing.running() != null && !lightWay()) doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null || !last) return reply;
		doing.interrupt(Interruption.CANCELLED);
		if (stop == null) stop = Stop.TIME_UP;
		return report();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return end().addTo(why.reply(doing(), ErrorCode.NOT_MINED));
	}

	private void begin(Ready ready, Consumer<ToolResult> ended) {
		walks = false;
		doing.begin(ready, ended);
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		Grid grid = around(player);
		Pos place = Walking.place(player, grid);
		if (grid.swims(place)) return ashore(grid, place);
		// Whoever has just placed a block still stands bent down for a moment, and does not reach as far.
		boolean settled = player.onGround() && player.getPose() == Pose.STANDING;
		unsettled = settled ? 0 : unsettled + 1;
		if (unsettled > 0 && unsettled <= WaitLimits.LANDING) return null;
		if (!pillar.holds(place)) pillar.leave();
		List<Pos> open = left().stream().filter(attempts::isOpen)
			.sorted(Comparator.comparingDouble(pos -> BlockSurroundings.at(pos).distToCenterSqr(player.getEyePosition())))
			.toList();
		if (stop == null && !open.isEmpty()) stop = stop(open.getFirst());
		boolean busy = light(place)
			|| stop == null && dig(grid, place, open)
			|| pillar.holds(place) && climb(grid, place, open)
			|| fetch(grid, place)
			|| mend(grid, place, stop == null ? open : List.of())
			|| stop == null && !open.isEmpty() && approach(grid, place, open);
		return busy ? null : report();
	}

	/**
	 * Begins to swim to the shore from which the vein seems soonest reached, for a player whom something has pushed into water; answers the reply when
	 * they do not get there. What there is to do is looked for anew on the shore.
	 */
	private ToolResult ashore(Grid grid, Pos place) {
		if (progress.isStuck()) {
			stop = Stop.STUCK;
			return report();
		}
		PathFinder.Result way = PathFinder.ashore(grid, place, p -> p.distance(vein.getFirst()) * Moves.ticks(0));
		if (!way.found()) return end().addTo(Walking.noShore(""));
		wanted = null;
		base = null;
		walk(grid, place, way.steps());
		return null;
	}

	/**
	 * Begins to put up a torch if the place needs one; answers whether it does. Not on ore of the same kind, which may be dug next, and not at a tree, where it
	 * could be in the way of a pillar.
	 */
	private boolean light(Pos place) {
		Ready torch = stop != null || lode.tree() || isOfLode(place.down(1)) ? null : torches.ready(place);
		if (torch == null) return false;
		begin(torch, torches::ended);
		return true;
	}

	/** The same in the middle of a walk, which ends there. Where to go is looked for anew then. */
	private boolean lightWay() {
		if (!walks || !player.onGround() || !light(BlockSurroundings.pos(player.blockPosition()))) return false;
		wanted = null;
		base = null;
		return true;
	}

	private List<Pos> left() {
		return vein.stream().filter(pos -> !pillar.has(pos)).filter(this::isOfLode).toList();
	}

	private boolean isOfLode(Pos pos) {
		return lode.has(BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(pos))));
	}

	private Stop stop(Pos next) {
		BlockPos pos = BlockSurroundings.at(next);
		return progress.stop(Tools.outcome(player, player.level().getBlockState(pos), pos), hasRoom());
	}

	/** Begins to dig the nearest block that is in sight and reach, or what is in front of one; answers whether there is one. */
	private boolean dig(Grid grid, Pos place, List<Pos> open) {
		Target target = target(place, open);
		if (target == null) return false;
		Pos block = target.block();
		String never = never(block);
		if (never != null) {
			attempts.giveUp(block, never);
			hopeless.add(block);
			return true;
		}
		BlockPos dig = target.dig();
		boolean itself = dig.equals(BlockSurroundings.at(block));
		if (!progress.hasTimeFor(Tools.ticks(player, player.level().getBlockState(dig), dig).orElse(0))) return true;
		String inFront = itself ? "" : BlockSurroundings.name(player.level(), dig) + " is in front of it, and cannot be dug: ";
		boolean floor = isFloor(grid, BlockSurroundings.pos(dig));
		wanted = null;
		begin(itself ? Breaking.ready(player, dig, false) : NaturalDigging.ready(player, dig, inTheWay::isNatural), result -> {
			if (result.ok()) {
				progress.worked();
				failedRoads = 0;
				if (itself) gathering.expect();
				if (floor) holes.add(BlockSurroundings.pos(dig));
				return;
			}
			attempts.failed(block, place, inFront + result.reason());
			// Whatever is not allowed is known before anything is tried.
			if (result.code() == ErrorCode.NOT_BROKEN) progress.failed();
		});
		return true;
	}

	/**
	 * Whether the block is one to walk on, so that there is a hole in the way without it. The ore and the rock below other ore are none, although they look
	 * like that once what is above them is gone.
	 */
	private boolean isFloor(Grid grid, Pos dig) {
		if (lode.tree()) return false;
		return trail.contains(dig) || floors.contains(dig) || !vein.contains(dig) && !vein.contains(dig.up(1)) && grid.standable(dig.up(1));
	}

	/** @param dig what to dig for the block: itself, or what is in front of it */
	private record Target(Pos block, BlockPos dig) {
	}

	/** The nearest block that the player sees and reaches from where they are, or else one behind something that can be dug, or null. */
	private Target target(Pos place, List<Pos> open) {
		Vec3 eye = player.position().add(0, player.getEyeHeight(Pose.STANDING), 0);
		Target hidden = null;
		for (Pos block : open) {
			BlockPos dig = attempts.mayTry(block, place) ? access.toDig(eye, block, place.down(1)) : null;
			if (dig == null) continue;
			if (dig.equals(BlockSurroundings.at(block))) return new Target(block, dig);
			if (hidden == null) hidden = new Target(block, dig);
		}
		return hidden;
	}

	/** Whether the block may be dug to get at the one behind it: neither one that the player has walked on nor one that was given up. */
	private boolean mayDig(BlockPos inFront) {
		Pos pos = BlockSurroundings.pos(inFront);
		return inTheWay.isNatural(player.level().getBlockState(inFront)) && !trail.contains(pos) && attempts.isOpen(pos);
	}

	/** Why the block has to stay wherever the player stands, or null. */
	private String never(Pos block) {
		BlockPos pos = BlockSurroundings.at(block);
		BreakRules.Block surroundings = BlockSurroundings.of(player, pos, true);
		return surroundings.fluid() != null ? BreakRules.refusal(surroundings) : MineRules.lost(lode, BlockSurroundings.lavaBelow(player.level(), pos));
	}

	/** Goes one block up on the pillar when that brings another log into reach, otherwise down. */
	private boolean climb(Grid grid, Pos place, List<Pos> open) {
		if (stop == null && height(grid, place, open) > 0) {
			raise(place);
			return true;
		}
		// Now is the time for what lies so high in the tree that nobody gets at it from the ground.
		if (stop == null && gathering.lyingThere().anyMatch(item -> shakeFromHere(place, item))) return true;
		done.add(place.down(1));
		begin(pillar.lower(), result -> {
			if (result.ok()) {
				pillar.lowered();
			} else {
				progress.failed();
				pillar.leave();
			}
		});
		return true;
	}

	private void raise(Pos place) {
		begin(pillar.raise(place), result -> {
			if (result.ok()) {
				pillar.raised(place);
				progress.worked();
			} else {
				done.add(place);
				progress.failed();
			}
		});
	}

	/** How many blocks the player needs under their feet there to get at one of the logs, or 0 if that does not help. */
	private int height(Grid grid, Pos place, List<Pos> open) {
		if (!lode.tree()) return 0;
		int most = pillar.growth();
		for (int blocks = 1; blocks <= most && !done.contains(place.up(blocks - 1)) && pillar.fits(grid, place, blocks); blocks++) {
			if (within(grid, place, open, player.blockInteractionRange(), blocks) != null) return blocks;
		}
		return 0;
	}

	/** Waits for what has dropped, or goes to where it lies; answers whether there is anything to do for it. */
	private boolean fetch(Grid grid, Pos place) {
		if (gathering.waits()) return true;
		ItemEntity item = gathering.next();
		if (item == null) return false;
		PathFinder.Result route = access.way(grid, place, item);
		if (route.found()) {
			gathering.goesFor(item);
			walk(grid, place, route.steps());
			return true;
		}
		Pos under = BlockSurroundings.pos(item.getOnPos());
		if (inTheWay.isInTree(under)) {
			shakeDown(grid, place, item, under);
			return true;
		}
		// A road could lead up into the tree.
		if (lode.tree()) {
			gathering.giveUp(item);
			return true;
		}
		gathering.goesFor(item);
		// The item can lie on the edge of a block with its middle beside it, where there may be no floor.
		begin(road(under.up(1), () -> gathering.isNear(item)), result -> {
			if (!result.ok()) gathering.giveUp(item);
		});
		return true;
	}

	/** Digs what the item lies on up in the tree, such as leaves, or what is in front of that, so that it falls; or goes to where the player gets at it. */
	private void shakeDown(Grid grid, Pos place, ItemEntity item, Pos under) {
		if (shakeFromHere(place, item)) return;
		PathFinder.Result route = access.way(grid, place, under, p -> {
			Vec3 eye = access.eyes(grid, p, 0);
			return access.reaches(eye, under) && toShake(eye, p, under) != null;
		});
		if (route.found()) {
			gathering.goesFor(item);
			walk(grid, place, route.steps());
		} else {
			gathering.giveUp(item);
		}
	}

	/** Begins to dig what the item lies on, or what is in front of that, if the player gets at it from where they are; answers whether they do. */
	private boolean shakeFromHere(Pos place, ItemEntity item) {
		BlockPos dig = toShake(player.getEyePosition(), place, BlockSurroundings.pos(item.getOnPos()));
		if (dig == null) return false;
		begin(NaturalDigging.ready(player, dig, inTheWay::isNatural), result -> {
			if (result.ok()) gathering.isFreer(item);
			else gathering.giveUp(item);
		});
		return true;
	}

	/** What to dig from there so that nothing is left at {@code under}, or null. */
	private BlockPos toShake(Vec3 eye, Pos place, Pos under) {
		return inTheWay.isInTree(under) ? access.toDig(eye, under, place.down(1)) : null;
	}

	/**
	 * Places a block where one was a part of the way, so that there is no hole in it, or goes to where that is possible; answers whether there is something
	 * to do for it. The player goes there only when all is mined, and what is right below such a hole is mined before.
	 */
	private boolean mend(Grid grid, Pos place, List<Pos> open) {
		List<Pos> torn = holes.open(grid, place).stream().filter(hole -> !open.contains(hole.down(1))).toList();
		Holes.Mending mending = holes.fromHere(grid, place, torn);
		if (mending != null) {
			begin(mending.ready(), result -> {
				if (result.ok()) {
					progress.worked();
					holes.mended();
					trail.add(mending.hole());
				} else {
					holes.failed(mending.hole(), place, result);
				}
			});
			return true;
		}
		if (torn.isEmpty() || !open.isEmpty() || progress.isStuck() || RoadBlocks.at(player, grid, torn.getFirst()).isEmpty()) return false;
		PathFinder.Result route = access.way(grid, place, torn.getFirst(), holes.places(grid, torn));
		if (!route.found()) return false;
		if (route.steps().isEmpty() && PlayerMotion.of(player).isInside(place)) holes.failed(grid, place, torn);
		else walk(grid, place, route.steps());
		return true;
	}

	/** Goes to where the player gets at one of the blocks; answers whether there may be such a place. */
	private boolean approach(Grid grid, Pos place, List<Pos> open) {
		if (!PlayerMotion.of(player).isInside(place)) {
			walk(grid, place, List.of());
			return true;
		}
		if (place.equals(base)) {
			base = null;
			raise(place);
			return true;
		}
		if (wanted != null) attempts.failed(wanted, place, "it is out of sight or reach from the place where you stood to mine it");
		wanted = null;
		Pos nearest = open.getFirst();
		if (walkTo(grid, place, nearest, p -> within(grid, p, open, Access.BESIDE, 0))
			|| walkTo(grid, place, nearest, p -> within(grid, p, open, player.blockInteractionRange(), 0))) return true;
		if (lode.tree()) {
			PathFinder.Result route = access.way(grid, place, nearest, p -> height(grid, p, open) > 0);
			if (route.found()) {
				base = end(place, route.steps());
				walk(grid, place, route.steps());
			} else {
				open.forEach(block -> attempts.giveUp(block, MineRules.tooHigh(pillar.growth() > 0)));
				hopeless.addAll(open);
			}
			return true;
		}
		begin(road(nearest, this::isAtOne), result -> {
			if (result.ok()) return;
			List<Pos> given = ++failedRoads == MAX_ROADS ? open : List.of(nearest);
			given.forEach(block -> attempts.giveUp(block, result.reason()));
			// From a doorway no way begins at all, and that changes as soon as the player is out of it.
			Grid now = around(player);
			if (result.code() == ErrorCode.NO_PATH && now.standable(Walking.place(player, now))) hopeless.addAll(given);
		});
		return true;
	}

	/** Goes to the nearest place from which the player gets at the block that {@code wanted} finds for it; answers whether there is one. */
	private boolean walkTo(Grid grid, Pos place, Pos nearest, Function<Pos, Pos> gets) {
		PathFinder.Result route = access.way(grid, place, nearest, p -> gets.apply(p) != null);
		if (!route.found()) return false;
		wanted = gets.apply(end(place, route.steps()));
		walk(grid, place, route.steps());
		return true;
	}

	private static Pos end(Pos place, List<Pos> steps) {
		return steps.isEmpty() ? place : steps.getLast();
	}

	/** The nearest of the blocks that the player gets at from that place, standing on so many blocks there, and that is so near seen from above, or null. */
	private Pos within(Grid grid, Pos place, List<Pos> open, double aside, int higher) {
		Vec3 eye = access.eyes(grid, place, higher);
		Pos feet = place.up(higher);
		for (Pos block : open) {
			if (block.distance(place) <= aside && access.reaches(eye, block) && attempts.mayTry(block, feet) && access.toDig(eye, block, feet.down(1)) != null) return block;
		}
		return null;
	}

	/** Whether the player gets at one of the blocks from where they are. */
	private boolean isAtOne() {
		return target(Walking.place(player, around(player)), left().stream().filter(attempts::isOpen).toList()) != null;
	}

	private Ready road(Pos target, BooleanSupplier enough) {
		Set<Pos> kept = Stream.concat(trail.stream(), vein.stream().filter(pos -> !attempts.isOpen(pos))).collect(Collectors.toSet());
		return RoadMaking.toward(player, target, new RoadAim("mine", false, inTheWay::isNatural, kept::contains, torches, enough));
	}

	private void walk(Grid grid, Pos place, List<Pos> steps) {
		begin(Ready.to(Walking.along(player, grid, Goal.at(end(place, steps)), place, steps, true)), result -> {
			if (!result.ok()) progress.failed();
		});
		walks = doing.running() != null;
	}

	private ToolResult report() {
		return end().told(stop, new MineReport.Scene(BlockSurroundings.pos(player.blockPosition()), torches.placed(), gathering.got(), gathering.lying()));
	}

	/** Ends the work: what is gone by now does not belong to it any more, whatever somebody places there later. */
	private MineReport end() {
		ended.accept(vein.stream().filter(this::isOfLode).toList());
		return new MineReport(lode, vein.size(), left().stream().map(block -> new MineReport.Left(block, attempts.why(block), outlook(block))).toList());
	}

	private MineReport.Outlook outlook(Pos block) {
		if (attempts.isOpen(block)) return MineReport.Outlook.OPEN;
		return hopeless.contains(block) ? MineReport.Outlook.SAME : MineReport.Outlook.UNSURE;
	}
}
