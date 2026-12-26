package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoorBlock;
import wayfarer.client.nav.Walking;
import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The world around the player in one tick, and where they get to in it. Client thread only. */
final class Look {
	/**
	 * Design choice: how many places to look at for one to stand, the nearest ones. On flat ground these are about 30 blocks to each side. Estimated from
	 * the time that {@link wayfarer.core.nav.PathFinder#MAX_VISITED} takes, this is a tenth of a tick. Cost: for a place farther away there is another search.
	 */
	static final int AROUND = 2_000;

	/** The blocks, for one who goes around doors, open or not, and does not think of the way back. */
	final Grid blocks;
	/** The same for one who does. */
	final Grid grid;
	final Pos place;
	private final Plot plot;
	/** The world without the pillar on which the player stands, because it goes before they walk. */
	final Grid ground;
	private final Pos foot;
	private final Map<Pos, Boolean> closing = new HashMap<>();
	private final Map<Pos, List<Region>> parts = new HashMap<>();
	private final List<Region> below = new ArrayList<>();
	private Region region;

	Look(LocalPlayer player, Plot plot, Helpers helpers) {
		this(player, plot, helpers, Walking.around(player).withoutDoorways());
	}

	/** @param blocks as {@link #blocks} */
	Look(LocalPlayer player, Plot plot, Helpers helpers, Grid blocks) {
		this.plot = plot;
		this.blocks = blocks;
		grid = blocks.andBack();
		place = Walking.place(player, grid);
		helpers.look(place);
		foot = helpers.foot(place);
		List<Pos> pillar = helpers.hold(place) ? helpers.pillar() : List.of();
		ground = pillar.isEmpty() ? blocks : (x, y, z) -> pillar.contains(new Pos(x, y, z)) ? Cell.OPEN : blocks.cell(x, y, z);
	}

	/** Where the player gets to once they are down from the pillar. */
	Region region() {
		if (region == null) region = Region.around(ground.andBack(), foot, AROUND);
		return region;
	}

	/**
	 * Those of these places to which they still get when the work is done, but for its doors: from outside when there is one there.
	 *
	 * @param finished what the work means for walking by then
	 */
	List<Pos> lasting(Map<Pos, Cell> finished) {
		Grid then = WaysOut.with(ground, finished).andBack();
		List<Pos> places = region().ticks().keySet().stream().filter(then::standable).toList();
		if (places.isEmpty()) return List.of();
		Pos outside = places.stream().filter(place -> !plot.isWithin(place)).findFirst().orElse(places.getFirst());
		Region reached = Region.around(then, outside, AROUND);
		return places.stream().filter(reached::has).toList();
	}

	/** Whether the block that goes there would close a way that is open now, or one that is to be left open for as long as there is something to do: a doorway. */
	boolean closes(Pos block) {
		return closing.computeIfAbsent(block, _ -> plot.isDoor(block) || WaysOut.parts(ground, plot.cells(block), region()::has));
	}

	/** Whether a player at {@code from} can still get away from the building when that block is there. */
	boolean leavesWayOut(Pos from, Pos block) {
		return !WaysOut.isClosedIn(after(from, block), region().ticks().size(), plot::isWithin);
	}

	/** The same as the world is now, for a place from which they may not get back to where they are. */
	boolean leavesWayOut(Pos from) {
		return !WaysOut.isClosedIn(part(below, ground, from), region().ticks().size(), plot::isWithin);
	}

	/**
	 * Whether a player who comes down to {@code last}, because the blocks under their feet go one after the other, gets away from there, or does not get
	 * away from where they are now, either.
	 */
	boolean leavesWayDown(Pos last) {
		Grid after = (x, y, z) -> x == last.x() && z == last.z() && y >= last.y() && y <= place.y() ? Cell.OPEN : blocks.cell(x, y, z);
		Region now = Region.around(blocks, place, AROUND);
		return WaysOut.isClosedIn(now, 0, plot::isWithin) || !WaysOut.isClosedIn(Region.around(after, last, AROUND), now.ticks().size(), plot::isWithin);
	}

	/**
	 * Whether a player at {@code from} gets no more to where others of these blocks are under their feet once that one is gone, although they do now.
	 *
	 * @param isLeft whether a block is one of them
	 */
	boolean cutsOff(Pos from, Pos block, Predicate<Pos> isLeft) {
		Grid after = WaysOut.with(ground, plot.cells(block)).andBack();
		Predicate<Pos> isOn = place -> isLeft.test(place.down(1)) || isLeft.test(place);
		return WaysOut.cutOff(after, block, region()::has, after(from, block)).stream()
			.anyMatch(place -> after(place, block).ticks().keySet().stream().anyMatch(isOn));
	}

	/** Where the player gets to from there when that block has closed a way. */
	Region after(Pos from, Pos block) {
		return part(parts.computeIfAbsent(block, _ -> new ArrayList<>()), WaysOut.with(ground, plot.cells(block)), from);
	}

	/** Where the player gets to from there in that world. Each part of it is searched once, and is one of the {@code known} ones then. */
	private static Region part(List<Region> known, Grid world, Pos from) {
		return known.stream().filter(part -> part.has(from)).findFirst().orElseGet(() -> {
			Region part = Region.around(world.andBack(), from, AROUND);
			known.add(part);
			return part;
		});
	}

	/** The world as it is now for one who opens the doors on their way, as goto does. One that no hand opens is as it is. */
	static Grid throughDoors(LocalPlayer player) {
		Grid blocks = Walking.around(player);
		return (x, y, z) -> {
			Cell cell = blocks.cell(x, y, z);
			return cell.kind() == Cell.Kind.DOORWAY && player.level().getBlockState(new BlockPos(x, y, z)).getBlock() instanceof DoorBlock door
				&& door.type().canOpenByHand() ? Cell.doorway(0, 0) : cell;
		};
	}

	/** Whether the player is in a closed room now. They can open its doors. */
	static boolean isClosedIn(LocalPlayer player, Plot plot, int widest) {
		Grid blocks = throughDoors(player);
		return WaysOut.isClosedIn(Region.around(blocks, Walking.place(player, blocks), AROUND), widest, plot.box());
	}
}
