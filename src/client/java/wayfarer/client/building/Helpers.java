package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.Pillar;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.building.InVain;
import wayfarer.core.building.Need;
import wayfarer.core.building.WaysDown;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The blocks that are there only for the work: the pillar that the player stands on, and those beside a place that touches nothing else. Client thread
 * only.
 */
final class Helpers {
	/** Estimated, not measured: how many ticks it takes to walk to a helper block besides breaking it, from anywhere around a house. */
	private static final int WALK = 60;
	/** Estimated, not measured: how many ticks it takes to jump and to place a block under the feet, and to fall down when it is gone. */
	private static final int RAISE = 15;
	/** Measured in creative mode: 5 ticks lie between two blocks of a pillar that the player takes away under their feet, although each of them is gone at once. */
	private static final int FALL = 5;

	/**
	 * For how many ticks what was taken away can still come back. Vanilla: nobody picks it up in the first 10 ({@code ItemEntity.setDefaultPickUpDelay}).
	 * Estimated, not measured: as many again for it to fall to the feet, and for the server to tell of it.
	 */
	private static final int COMING = 20;

	private final LocalPlayer player;
	private final Plot plot;
	private final HelperBlocks blocks;
	private final Pillar pillar;
	private final Access access;
	private final Spills spills;
	/** The pillars from which the player has stepped onto the building, each with its blocks, the lowest first. They stay until the player comes down on them. */
	private final Deque<List<Pos>> left = new ArrayDeque<>();
	/** How many ticks it takes to walk back to the top of the last one of these. */
	private double back;
	/** Those beside a place, and which place that is; null for the rest of a pillar that the player has fallen from. */
	private final Map<Pos, Pos> beside = new LinkedHashMap<>();
	/** Those that could not be taken away. */
	private final Set<Pos> stay = new HashSet<>();
	/** Those to which there was no way, until everything is tried once more. From elsewhere, such as from the top of a pillar, they can be in reach. */
	private final Set<Pos> away = new HashSet<>();
	/** From where which of them could not be, although it seemed so. */
	private final InVain inVain;
	/** What the building still takes, which none of them is made of. */
	private List<Need> needs = List.of();
	private int many;
	/** In which tick of the player one of them was taken away for the last time. */
	private int taken = -COMING;
	/** On how many of them the player stands at most to place something, or to dig it. */
	private int highest = HelperBlocks.MAX_PILLAR;
	/** How many they had at the least while all of the work was tried for the last time. */
	private int fewest = Integer.MAX_VALUE;

	Helpers(LocalPlayer player, Plot plot) {
		this.player = player;
		this.plot = plot;
		blocks = new HelperBlocks(FloorBlocks.ALL, id -> Need.spare(needs, id, Materials.count(player, id)));
		pillar = new Pillar(player, blocks);
		access = new Access(player, _ -> false);
		spills = new Spills(player, plot.hoppers(), this::has);
		inVain = new InVain(player.blockInteractionRange());
	}

	/** Takes note that a block of the work has come or gone there. */
	void changed(Pos block) {
		inVain.changed(block);
		spills.changed();
	}

	/** Forgets to which of them there was no way, to try all of it once more. */
	void forget() {
		away.clear();
		fewest = Integer.MAX_VALUE;
	}

	/** Takes note that the player looks for what they can do with as many as they have now. */
	void tried() {
		fewest = Math.min(fewest, own());
	}

	/** Whether they have more by now than when they did so, so that they can get at more. */
	boolean haveMore() {
		return own() > fewest;
	}

	/** Leaves to the building what it still takes from now on. */
	void leave(List<Need> needs) {
		this.needs = needs;
		// What is there of an earlier call comes back to them as well.
		many = Math.max(many, blocks.all() + there().size());
	}

	/** On how many the player could stand when they had the most of them. What they have just taken away comes back to them only a moment later. */
	int most() {
		return Math.min(highest, many);
	}

	/** On how many they could stand elsewhere, when they were down from the pillar. */
	int elsewhere() {
		return Math.min(highest, spare());
	}

	/**
	 * Lets the player stand as high for each place as they do to get onto the building; answers whether that is new.
	 *
	 * @param places where they get to: from the lowest of these, higher than the top of the building is of no use
	 */
	boolean goHigher(Collection<Pos> places) {
		int lowest = places.stream().mapToInt(Pos::y).min().orElse(player.getBlockY());
		int most = Math.min(wayUp(), ofUse(lowest));
		if (most <= highest) return false;
		highest = most;
		return true;
	}

	/** How many a pillar has at most over which the player gets onto the building: as many as they had for it, when there is time to go up and down on it. */
	int wayUp() {
		return Math.min(many, inTime());
	}

	/** How many there is time for to go up and down on, whether they have as many or not. */
	private int inTime() {
		return WorkProgress.PILLAR_TICKS / each();
	}

	/** How long it takes to go up on one and to take it away again on the way down. */
	private int each() {
		return RAISE + (blocks.all() == 0 ? 0 : pillar.breaking(BlockSurroundings.pos(player.blockPosition())));
	}

	/** How long it takes to get up to that height on a pillar and down again. They reach something there from farther down, which leaves time to go to it. */
	int ticksUpTo(int y) {
		return Math.max(0, y - player.getBlockY()) * each();
	}

	/** How many they have when they are down from the pillar. */
	int own() {
		return blocks.all() + pillar.blocks().size();
	}

	/** Whether some that the player has just taken away may still come back to them. In creative mode nothing drops. */
	boolean areComing() {
		return !player.hasInfiniteMaterials() && player.tickCount - taken < COMING;
	}

	/** Whether the player has a block for one more. */
	boolean haveSpare() {
		return haveMoreThan(0);
	}

	/** Whether they have more blocks for them than that. */
	boolean haveMoreThan(int few) {
		return blocks.all() > few;
	}

	/**
	 * Takes over those that an earlier call has left, so that they are taken away. A pillar over which the player gets down goes only when they do. Where
	 * something else is by now, nobody touches that.
	 *
	 * @param before each with its id
	 */
	void takeOver(Map<Pos, String> before) {
		before.forEach((block, id) -> {
			if (BlockSurroundings.id(state(block)).equals(id)) beside.put(block, null);
		});
		takeWaysDown(beside.keySet()).forEach(beside::remove);
	}

	/** Takes over the pillars among these blocks over which the player gets down, so that they go when the player does; answers of which blocks these are. */
	List<Pos> takeWaysDown(Set<Pos> blocks) {
		if (blocks.isEmpty()) return List.of();
		Grid grid = Walking.around(player).remembered();
		List<List<Pos>> pillars = WaysDown.pillars(grid, blocks, Walking.place(player, grid));
		left.addAll(pillars);
		return pillars.stream().flatMap(List::stream).toList();
	}

	/** Takes note of where the player stands now, and of what somebody else has taken away. */
	void look(Grid blocks, Pos place) {
		if (!pillar.holds(place)) fallen();
		if (!left.isEmpty() && pillar.blocks().isEmpty()) {
			List<Pos> last = left.getLast();
			PathFinder.Result way = PathFinder.find(blocks, place, Goal.at(last.getLast().up(1)));
			back = way.ticks();
			if (!last.stream().allMatch(plot::isSolid) || !way.found()) {
				left.stream().flatMap(List::stream).forEach(block -> beside.put(block, null));
				left.clear();
			} else if (last.getLast().equals(place.down(1))) {
				left.removeLast().forEach(pillar::raised);
			}
		}
		beside.keySet().removeIf(block -> !plot.isSolid(block) || plot.isDone(block));
	}

	/** Takes note that the player steps from the pillar onto the building, and comes back to it. */
	void leave() {
		left.addLast(pillar.blocks());
		pillar.leave();
	}

	/** The pillars that the player has left like that, the lowest first. */
	List<List<Pos>> left() {
		return List.copyOf(left);
	}

	/** Takes note that the player does not get down from the pillar block by block any more. What is there of it counts as the others do. */
	void fallen() {
		pillar.blocks().forEach(block -> beside.put(block, null));
		pillar.leave();
	}

	/** Whether one that is there would fall into a hopper when the player takes it away. In a machine it would do more harm than it was of use. */
	boolean isLost(Pos block) {
		return spills.isLost(block);
	}

	/** Whether that can be what keeps the player from a place. */
	boolean isBesideHopper(Pos place) {
		return spills.isBeside(place, player.blockInteractionRange());
	}

	/** Whether the player stands on the pillar. */
	boolean hold(Pos place) {
		return pillar.holds(place);
	}

	/** The place where the pillar stands, or the same place when the player does not stand on it. */
	Pos foot(Pos place) {
		return hold(place) ? pillar.blocks().getFirst() : place;
	}

	/** The blocks of the pillar. */
	List<Pos> pillar() {
		return pillar.blocks();
	}

	private Stream<Pos> all() {
		return Stream.concat(Stream.concat(beside.keySet().stream(), left.stream().flatMap(List::stream)), pillar.blocks().stream());
	}

	boolean has(Pos block) {
		return beside.containsKey(block) || pillar.has(block) || left.stream().anyMatch(blocks -> blocks.contains(block));
	}

	/** Those beside places, and what is left of a pillar over which the player does not get down any more. */
	Set<Pos> beside() {
		return Set.copyOf(beside.keySet());
	}

	/** Those that are still to be taken away, but for the pillar on which the player stands. */
	List<Pos> toGo() {
		return beside.keySet().stream().filter(block -> !stay.contains(block) && !away.contains(block)).toList();
	}

	/** Whether none is there any more. */
	boolean isGone() {
		return all().noneMatch(plot::isSolid);
	}

	/** How many more the player can stand on with what they carry. */
	int growth() {
		int size = pillar.blocks().size();
		// One that is higher than that already, such as from an earlier call, is there because nothing lower would do. So they go on up on it.
		return Math.max(0, Math.min((size > highest ? wayUp() : highest) - size, blocks.all()));
	}

	/** How many more they go up when they stand on a pillar already: as many as they get down over again, because that takes less than another pillar later on. */
	int onwards() {
		return Math.max(growth(), Math.min(wayUp() - pillar.blocks().size(), blocks.all()));
	}

	/** How many more blocks the player has for them. */
	int spare() {
		return blocks.all();
	}

	/** How many ticks it takes about to place one more under the player's feet and to take it away again. */
	double each(Pos place) {
		return RAISE + (haveSpare() ? pillar.breaking(place) : 0);
	}

	/** Whether they can stand there on so many more, and take these away again. */
	boolean fit(Grid grid, Pos place, int higher) {
		return most(grid, place, higher) == higher;
	}

	/** How high a pillar can be there that is of use for the work, whether they have as many blocks or not, or -1 when they cannot even stand there. */
	int room(Grid grid, Pos place) {
		return most(grid, place, Math.max(0, Math.min(inTime(), ofUse(place.y()))));
	}

	/** On how many blocks a player who stands that high without them is on top of all of the work. More are of no use. */
	private int ofUse(int feet) {
		return plot.box().y2() + 1 - feet;
	}

	/** On how many more they can do so, up to {@code highest}, or -1 when they cannot even stand there. */
	int most(Grid grid, Pos place, int highest) {
		return pillar.most(grid, place, (int) Stream.iterate(place, block -> block.up(1)).limit(highest).takeWhile(block -> !plot.isWet(block) && !isLost(block)).count());
	}

	/**
	 * Placing one there. It counts as one of them from now on, because the server can still place it when the player is stopped meanwhile.
	 *
	 * @param target the place that it is for, or null for one to stand on
	 */
	Ready place(Pos block, Pos target) {
		Ready ready = pillar.raise(block);
		if (ready.action() != null) beside.put(block, target);
		return ready;
	}

	/** Takes note that the player stands on the one that was placed last. */
	void raised(Pos place) {
		beside.remove(place);
		pillar.raised(place);
	}

	/** Taking away the one that the player stands on. */
	Ready lower() {
		return pillar.lower();
	}

	void lowered() {
		taken = player.tickCount;
		pillar.lowered();
	}

	/** How many ticks it takes about to take all of them away. On a large building, the way back to the pillar can take longer than the pillar itself. */
	int ticks() {
		return toGo().stream().mapToInt(block -> WALK + breaking(block)).sum()
			+ Stream.concat(left.stream().flatMap(List::stream), pillar.blocks().stream()).mapToInt(block -> FALL + breaking(block)).sum()
			+ (left.isEmpty() ? 0 : (int) back + (left.size() - 1) * WALK);
	}

	private int breaking(Pos block) {
		BlockPos at = BlockSurroundings.at(block);
		return Tools.ticks(player, player.level().getBlockState(at), at).orElse(0);
	}

	/** Those beside places that are no longer needed, because these have got their block. */
	private List<Pos> done(Predicate<Pos> isLeft) {
		return beside.entrySet().stream().filter(block -> !stay.contains(block.getKey()) && (block.getValue() == null || !isLeft.test(block.getValue())))
			.map(Map.Entry::getKey).toList();
	}

	/**
	 * The first of them that is no longer needed and that the player can take away from where they are, or null.
	 *
	 * @param may whether they may do so from there, because it is not their only way back
	 */
	Pos toClear(Pos place, Predicate<Pos> isLeft, BiPredicate<Pos, Pos> may) {
		Vec3 eye = player.position().add(0, player.getEyeHeight(Pose.STANDING), 0);
		return done(isLeft).stream().filter(block -> isInSight(eye, block, place) && may.test(place, block)).findFirst().orElse(null);
	}

	/**
	 * The way to where the player can take away the first of them that is no longer needed, or null. Those to which there is none are left out from then on,
	 * unless the player has yet to come down from the building: from there they get at others.
	 *
	 * @param here whether they stand in the middle of {@code place}, from where none of them can be taken away
	 * @param may  as for {@link #toClear}
	 */
	List<Pos> wayToClear(Grid grid, Pos place, boolean here, Predicate<Pos> isLeft, BiPredicate<Pos, Pos> may) {
		List<Pos> all = done(isLeft).stream().filter(block -> !away.contains(block)).toList();
		// Of two places from which it only seems to be in sight, the one would lead to the other and back for ever.
		if (here) all.forEach(block -> inVain.add(place, block));
		for (Pos block : all) {
			PathFinder.Result way = access.way(grid, place, block, from -> !inVain.has(from, block) && isInSight(access.eyes(grid, from, 0), block, from) && may.test(from, block));
			if (way.found()) return way.steps();
			if (left.isEmpty() && pillar.blocks().isEmpty()) away.add(block);
		}
		return null;
	}

	private boolean isInSight(Vec3 eye, Pos block, Pos place) {
		return access.reaches(eye, block) && BlockSurroundings.at(block).equals(access.toDig(eye, block, place.down(1)));
	}

	void cleared(Pos block) {
		taken = player.tickCount;
		beside.remove(block);
		inVain.changed(block);
	}

	/** Leaves it where it is, because it could not be taken away. */
	void giveUp(Pos block) {
		stay.add(block);
	}

	/** Those that are there, the lowest first, each with its id. */
	Map<Pos, String> there() {
		Map<Pos, String> there = new LinkedHashMap<>();
		all().filter(plot::isSolid).sorted(Pos.UPWARD).forEach(block -> there.put(block, BlockSurroundings.id(state(block))));
		return there;
	}

	/** For the reply. */
	List<Block> told() {
		return there().entrySet().stream().map(block -> new Block(block.getKey(), block.getValue(), null)).toList();
	}

	private BlockState state(Pos block) {
		return player.level().getBlockState(BlockSurroundings.at(block));
	}
}
