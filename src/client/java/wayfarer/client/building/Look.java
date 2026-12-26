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
	private final Site site;
	/** The world without the pillar on which the player stands, because it goes before they walk. */
	final Grid ground;
	private final Pos foot;
	private final Map<Pos, Boolean> closing = new HashMap<>();
	private final Map<Pos, List<Region>> parts = new HashMap<>();
	private final List<Region> below = new ArrayList<>();
	private Region region;

	Look(LocalPlayer player, Site site, Helpers helpers) {
		this.site = site;
		blocks = Walking.around(player).withoutDoorways();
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

	/** Those of these places to which they still get when the building is finished, but for its doors: from outside when there is one there. */
	List<Pos> lasting() {
		Grid finished = WaysOut.with(ground, site.finished()).andBack();
		List<Pos> places = region().ticks().keySet().stream().filter(finished::standable).toList();
		if (places.isEmpty()) return List.of();
		Pos outside = places.stream().filter(place -> !WaysOut.isAt(site.box(), place)).findFirst().orElse(places.getFirst());
		Region then = Region.around(finished, outside, AROUND);
		return places.stream().filter(then::has).toList();
	}

	/** Whether the block that goes there would close a way that is open now, or one that is to be left open for as long as there is something to do: a doorway. */
	boolean closes(Pos block) {
		return closing.computeIfAbsent(block, _ -> site.isDoor(block) || WaysOut.parts(ground, site.cells(block), region()::has));
	}

	/** Whether a player at {@code from} can still get away from the building when that block is there. */
	boolean leavesWayOut(Pos from, Pos block) {
		return !WaysOut.isClosedIn(after(from, block), region().ticks().size(), site.box());
	}

	/** The same as the world is now, for a place from which they may not get back to where they are. */
	boolean leavesWayOut(Pos from) {
		return !WaysOut.isClosedIn(part(below, ground, from), region().ticks().size(), site.box());
	}

	/** Where the player gets to from there when that block has closed a way. */
	Region after(Pos from, Pos block) {
		return part(parts.computeIfAbsent(block, _ -> new ArrayList<>()), WaysOut.with(ground, site.cells(block)), from);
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
	static boolean isClosedIn(LocalPlayer player, Site site, int widest) {
		Grid blocks = throughDoors(player);
		return WaysOut.isClosedIn(Region.around(blocks, Walking.place(player, blocks), AROUND), widest, site.box());
	}
}
