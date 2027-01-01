package wayfarer.client.mining;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
import wayfarer.client.road.Pillar;
import wayfarer.client.road.RoadAim;
import wayfarer.client.road.RoadBlocks;
import wayfarer.client.road.RoadMaking;
import wayfarer.client.road.Torches;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Names;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Tools;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.mining.Amount;
import wayfarer.core.mining.Lode;
import wayfarer.core.mining.MineReport;
import wayfarer.core.mining.MineRules;
import wayfarer.core.mining.Stop;
import wayfarer.core.mining.WayIn;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.HelperBlocks;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Mining a vein or felling a tree, as much of it as {@link Amount} says. Besides the {@link MiningSteps}, the player places blocks under their feet, puts up torches and digs roads for it. */
final class MineWork extends MiningSteps {
	/** Design choice: a vein to which two roads were not found is left. Cost: a third one could have led to another part of it. */
	private static final int MAX_ROADS = 2;

	private final Lode lode;
	private final Phrase name;
	/** All blocks that there were at first, the named one first. */
	private final List<Pos> vein;
	private final int count;
	/** With what the AI wants the blocks to be dug. What is only in the way, and a pillar, the player digs with what they choose. */
	private final ToolWish wish;
	/** Whether the player has the right tool for the next block. */
	private boolean tool = true;
	/** The tool that they lack for it, see {@link Tools#missing}. */
	private String missing;
	/** What comes of another call for the blocks that were given up, where that is known. */
	private final Map<Pos, MineReport.Outlook> outlooks = new HashMap<>();
	private final InTheWay inTheWay;
	private final Access access;
	private final Gathering gathering;
	private final Pillar pillar;
	/** Around all blocks of the vein or the tree, and of the pillars. */
	private AABB area;
	private final Torches torches;
	/** Where to begin a pillar, or null. */
	private Pos base;
	/**
	 * Where no block is placed for one any more: it was not possible, or the player has been on top of that block until there was nothing more to dig. What
	 * still seems to be in reach from up there is hidden by the pillar itself.
	 */
	private final Set<Pos> done = new HashSet<>();
	/** Ore on which somebody could stand when the call began: a part of the way that an earlier one has left, or of the floor of a cave. */
	private final Set<Pos> floors;
	/** Where a block to walk on was that this work has dug. The roads that it makes are ways of their own, and stay as they are. */
	private final Holes holes;
	private int failedRoads;
	private final Consumer<List<Pos>> ended;

	/**
	 * @param count how many blocks the AI wants
	 * @param ended is told at the end which blocks are still there
	 */
	MineWork(LocalPlayer player, Lode lode, List<Pos> vein, int count, ToolWish wish, Consumer<List<Pos>> ended) {
		super(player);
		this.lode = lode;
		this.vein = vein;
		this.count = count;
		this.wish = wish;
		this.ended = ended;
		name = Names.of(player.level().getBlockState(BlockSurroundings.at(vein.getFirst())));
		Grid grid = around(player);
		floors = lode.tree() ? Set.of() : vein.stream().filter(pos -> grid.standable(pos.up(1))).collect(Collectors.toSet());
		inTheWay = new InTheWay(player, lode, wish);
		access = new Access(player, this::mayDig);
		holes = new Holes(player, access);
		pillar = Pillar.of(player);
		area = vein.stream().map(pos -> new AABB(BlockSurroundings.at(pos))).reduce(AABB::minmax).orElseThrow();
		gathering = new Gathering(player, () -> ItemsAround.area(area), this::isToPickUp);
		torches = new Torches(player);
	}

	/** What the vein or the tree drops, and what the player has placed to stand on. */
	private boolean isToPickUp(ItemEntity item) {
		String id = Carried.id(item.getItem().getItem());
		return lode.gives(id) || pillar.isMadeOf(id);
	}

	/** Id of the item that the block drops with the tool for it: with silk touch the block itself. */
	String drop(Pos block) {
		BlockPos pos = BlockSurroundings.at(block);
		BlockState state = player.level().getBlockState(pos);
		return Tools.hasSilkTouch(player, state, pos, wish) ? BlockSurroundings.id(state) : lode.drop();
	}

	/** Whether the inventory has room for what the block drops. */
	boolean hasRoom(Pos block) {
		return gathering.hasRoom(drop(block));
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
	public String howFar() {
		return mined() + "/" + (tool ? vein.size() : Math.min(count, vein.size()));
	}

	private int mined() {
		return vein.size() - left().size();
	}

	@Override
	protected Pos middle() {
		return vein.getFirst();
	}

	@Override
	protected boolean goOn(Grid grid, Pos place) {
		if (!pillar.holds(place)) pillar.leave();
		List<Pos> open = open(grid, place);
		if (stop == null && !open.isEmpty()) stop = stop(open.getFirst());
		return light(place)
			|| stop == null && dig(grid, place, open)
			|| pillar.holds(place) && climb(grid, place, open)
			|| fetch(grid, place)
			|| mend(grid, place, stop == null ? open : List.of())
			|| stop == null && !open.isEmpty() && approach(grid, place, open);
	}

	/**
	 * What is to be dug yet, in the order in which the player does it, or nothing when there is enough. A block that no way was found to is only among it when the
	 * player gets at it from where they are.
	 */
	private List<Pos> open(Grid grid, Pos place) {
		List<Pos> open = left().stream().filter(pos -> attempts.mayApproach(pos) || target(grid, place, List.of(pos)) != null).toList();
		if (open.isEmpty()) return open;
		BlockPos any = BlockSurroundings.at(open.getFirst());
		BlockState state = player.level().getBlockState(any);
		tool = Tools.isMadeFor(player, state, any, wish);
		missing = Tools.missing(player, state, any, wish);
		if (!Amount.goesOn(mined(), count, tool, true)) return List.of();
		Comparator<Pos> nearest = Comparator.comparingDouble(pos -> BlockSurroundings.at(pos).distToCenterSqr(player.getEyePosition()));
		// Of a tree that the player does not fell as a whole, the upper part stays below its leaves, so that it is a tree for the next call as well.
		return open.stream().sorted(lode.tree() && !tool ? Comparator.comparingInt(Pos::y).thenComparing(nearest) : nearest).toList();
	}

	@Override
	protected void forgetAim() {
		super.forgetAim();
		base = null;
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

	/** Puts up a torch in the middle of a walk as well. Where to go is looked for anew then. */
	@Override
	protected boolean turnsAside() {
		if (!light(BlockSurroundings.pos(player.blockPosition()))) return false;
		forgetAim();
		return true;
	}

	private List<Pos> left() {
		return vein.stream().filter(this::isOfLode).toList();
	}

	private boolean isOfLode(Pos pos) {
		return lode.has(BlockSurroundings.id(player.level().getBlockState(BlockSurroundings.at(pos))));
	}

	private Stop stop(Pos next) {
		BlockPos pos = BlockSurroundings.at(next);
		return progress.stop(Tools.outcome(player, player.level().getBlockState(pos), pos, wish), hasRoom(next));
	}

	/** Begins to dig the nearest block that is in sight and reach, or what is in front of one; answers whether there is one. */
	private boolean dig(Grid grid, Pos place, List<Pos> open) {
		Target target = target(grid, place, open);
		if (target == null) return false;
		Pos block = target.block();
		if (hasToStay(block)) return true;
		BlockPos dig = target.dig();
		boolean itself = dig.equals(BlockSurroundings.at(block));
		BlockState state = player.level().getBlockState(dig);
		if (!progress.hasTimeFor(Tools.ticks(player, state, dig, inTheWay.with(state)).orElse(0))) return true;
		String inFront = itself ? "" : BlockSurroundings.name(player.level(), dig) + " is in front of it, and cannot be dug: ";
		boolean floor = isFloor(grid, BlockSurroundings.pos(dig));
		wanted = null;
		begin(itself ? Breaking.ready(player, dig, wish) : inTheWay.ready(dig), result -> {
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
	private Target target(Grid grid, Pos place, List<Pos> open) {
		Vec3 eye = access.eyes(grid, place);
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

	/** Gives the block up if it has to stay wherever the player stands; answers whether it has to. */
	private boolean hasToStay(Pos block) {
		BlockPos pos = BlockSurroundings.at(block);
		BreakRules.Block surroundings = BlockSurroundings.of(player, pos, true);
		String why = surroundings.fluid() != null ? BreakRules.refusal(surroundings) : MineRules.lost(lode, BlockSurroundings.lavaBelow(player.level(), pos));
		if (why == null) return false;
		attempts.giveUp(block, why);
		outlooks.put(block, MineReport.Outlook.SAME);
		return true;
	}

	/** Goes one block up on the pillar when that brings another log into reach, otherwise down. */
	private boolean climb(Grid grid, Pos place, List<Pos> open) {
		if (stop == null && height(grid, place, open, pillar.growth()) > 0) {
			raise(place);
			return true;
		}
		// Now is the time for what lies so high in the tree that nobody gets at it from the ground. So the player first sees where it comes to rest.
		if (stop == null && gathering.waitsForWhatIsAbove()) return true;
		if (stop == null && gathering.lyingThere().anyMatch(item -> shakeFromHere(place, item))) return true;
		done.add(place.down(1));
		begin(pillar.lower(), result -> {
			if (result.ok()) {
				pillar.lowered();
				// What drops from the pillar itself lies below, so nothing is waited for before the last block of it is gone.
				if (pillar.blocks().isEmpty()) gathering.expect();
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
				area = area.minmax(new AABB(BlockSurroundings.at(place)));
				progress.worked();
			} else {
				done.add(place);
				progress.failed();
			}
		});
	}

	/** How many blocks the player needs under their feet there to get at one of the logs, or 0 if {@code most} do not help. */
	private int height(Grid grid, Pos place, List<Pos> open, int most) {
		if (!lode.tree()) return 0;
		for (int blocks = 1; blocks <= most && !done.contains(place.up(blocks - 1)) && pillar.fits(grid, place, blocks); blocks++) {
			if (within(grid, place, open, player.blockInteractionRange(), blocks) != null) return blocks;
		}
		return 0;
	}

	/** Waits for what has dropped, or goes to where it lies; answers whether there is anything to do for it. */
	private boolean fetch(Grid grid, Pos place) {
		if (gathering.waits()) return true;
		ItemEntity item = access.next(grid, place, gathering.lyingThere());
		if (item == null) return false;
		PathFinder.Result route = access.way(grid, place, item);
		if (route.found()) {
			gathering.goesFor(item);
			goFor(grid, place, route, access, item);
			return true;
		}
		Pos under = BlockSurroundings.pos(item.getOnPos());
		if (inTheWay.isInTree(under)) {
			shakeDown(grid, place, item, under);
			return true;
		}
		// A road could lead up into the tree.
		if (lode.tree()) {
			gathering.findsNoWay(item);
			return true;
		}
		gathering.goesFor(item);
		// The item can lie on the edge of a block with its middle beside it, where there may be no floor.
		begin(road(under.up(1), () -> ItemFlight.comesTo(player, item), p -> access.picksUpOnceDug(p, item)), result -> {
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
			gathering.findsNoWay(item);
		}
	}

	/** Begins to dig what the item lies on, or what is in front of that, if the player gets at it from where they are; answers whether they do. */
	private boolean shakeFromHere(Pos place, ItemEntity item) {
		BlockPos dig = toShake(player.getEyePosition(), place, BlockSurroundings.pos(item.getOnPos()));
		if (dig == null) return false;
		begin(inTheWay.ready(dig), result -> {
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
		missed(place);
		Pos nearest = open.getFirst();
		if (hasToStay(nearest)) return true;
		if (walkTo(grid, place, nearest, p -> within(grid, p, open, Access.BESIDE, 0))
			|| walkTo(grid, place, nearest, p -> within(grid, p, open, player.blockInteractionRange(), 0))) return true;
		if (lode.tree()) {
			PathFinder.Result route = access.way(grid, place, nearest, p -> height(grid, p, open, pillar.growth()) > 0);
			if (route.found()) {
				base = end(place, route.steps());
				walk(grid, place, route.steps());
			} else {
				boolean blocks = pillar.growth() < HelperBlocks.MAX_PILLAR
					&& access.way(grid, place, nearest, p -> height(grid, p, open, HelperBlocks.MAX_PILLAR) > 0).found();
				// Whoever gets to below it lacks the height, and everybody else the way.
				boolean cutOff = !blocks && !access.way(grid, place, nearest, p -> p.distance(nearest) <= Access.BESIDE).found();
				open.forEach(block -> {
					attempts.giveUp(block, cutOff ? MineRules.cutOff() : MineRules.tooHigh(blocks));
					outlooks.put(block, blocks ? MineReport.Outlook.HIGHER : cutOff ? MineReport.Outlook.NO_WAY : MineReport.Outlook.SAME);
				});
			}
			return true;
		}
		Pos in = WayIn.to(nearest, place, Region.around(grid, place, PathFinder.MAX_VISITED));
		if (!in.equals(place)) {
			walk(grid, place, wayTo(grid, place, in).steps());
			return true;
		}
		begin(road(nearest, () -> isAtOne() || !progress.hasTimeFor(0), p -> !p.equals(place) && isNear(p, nearest)), result -> {
			if (result.ok()) {
				wanted = nearest;
				return;
			}
			List<Pos> given = ++failedRoads == MAX_ROADS ? open : List.of(nearest);
			given.forEach(block -> attempts.noWay(block, result.reason()));
			// From a doorway no way begins at all, and that changes as soon as the player is out of it.
			Grid now = around(player);
			if (result.code() == ErrorCode.NO_PATH && now.standable(Walking.place(player, now))) {
				given.forEach(block -> outlooks.put(block, MineReport.Outlook.NO_WAY));
			}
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

	/** The nearest of the blocks that the player gets at from that place, standing on so many blocks there, and that is so near seen from above, or null. */
	private Pos within(Grid grid, Pos place, List<Pos> open, double aside, int higher) {
		Vec3 eye = access.eyes(grid, place, higher);
		Pos feet = place.up(higher);
		for (Pos block : open) {
			if (block.distance(place) <= aside && access.reaches(eye, block) && attempts.mayTry(block, feet) && access.toDig(eye, block, feet.down(1)) != null) return block;
		}
		return null;
	}

	/**
	 * Whether the hand gets at the block from that place, when no road leads to where the block itself is, such as with lava above it or no floor below. Design choice:
	 * what is in between does not count, because some of it is gone once the player is there. Cost: where something has to stay in front of the block, a road is made in vain,
	 * for at most as many places as {@link Attempts} tries.
	 */
	private boolean isNear(Pos place, Pos block) {
		return !place.down(1).equals(block) && attempts.mayTry(block, place) && access.reaches(access.eyesOnceDug(place), block);
	}

	/** Whether the player gets at one of the blocks from where they are. */
	private boolean isAtOne() {
		Grid grid = around(player);
		return target(grid, Walking.place(player, grid), left().stream().filter(attempts::isOpen).toList()) != null;
	}

	private Ready road(Pos target, BooleanSupplier enough, Predicate<Pos> near) {
		Set<Pos> kept = Stream.concat(trail.stream(), vein.stream().filter(pos -> !attempts.isOpen(pos))).collect(Collectors.toSet());
		return RoadMaking.toward(player, target, new RoadAim("mine", false, inTheWay::isNatural, kept::contains, torches, enough, near, _ -> {
		}, inTheWay::with));
	}

	@Override
	protected ToolResult report() {
		return end().told(count, stop,
			new MineReport.Scene(BlockSurroundings.pos(player.blockPosition()), torches.placed(), Amount.slow(missing), gathering.got(), gathering.lying()));
	}

	@Override
	protected ToolResult addTo(ToolResult error) {
		return end().addTo(error);
	}

	/** Ends the work: what is gone by now does not belong to it any more, whatever somebody places there later. */
	private MineReport end() {
		List<Pos> left = left();
		ended.accept(left);
		return new MineReport(lode, vein.size(), left.stream().map(block -> new MineReport.Left(block, attempts.why(block), outlook(block))).toList());
	}

	private MineReport.Outlook outlook(Pos block) {
		return attempts.mayApproach(block) ? MineReport.Outlook.OPEN : outlooks.getOrDefault(block, MineReport.Outlook.UNSURE);
	}
}
