package wayfarer.core.penning;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * What is inside of a fence that nothing gets out of while its gates are closed.
 *
 * @param places all places in it that an animal can walk to
 * @param gates  those between one of these and a place outside, at least one
 */
public record Enclosure(Set<Pos> places, List<Gate> gates) {
	/**
	 * Design choice: a larger area does not count as a pen, as in blockagent ({@code PenScan.MAX_CELLS}); it is 32 blocks by 32. Cost: a larger one is
	 * refused.
	 */
	static final int MOST_PLACES = 1024;
	/**
	 * Vanilla: an animal on a slack lead walks toward the point that is so many blocks away from whoever holds it, on the straight line between them
	 * ({@code PathfinderMob.closeRangeLeashBehaviour}).
	 */
	public static final double FOLLOWS = 2;
	/**
	 * Vanilla: it stops as soon as it is in the block of that point, or in one right beside it ({@code PathNavigation.moveTo} with a reach of 1). So one that is
	 * in the gate comes on when that block is at least so many blocks away from the gate, as one walks. Derived: in the block behind the gate it stops half of its
	 * width before the middle ({@code PathNavigation.followThePath}) and slides on 0.1 blocks, as its speed of 0.088 falls to 0.546 in each tick. With the 0.125
	 * that the planks take it is clear of them there when it is up to 0.97 wide. Those that fit through a gate are 0.9 at most.
	 */
	static final int COMES_ON = 2;
	/**
	 * Design choice: how far from the gate the player takes the lead off, where there is room for that. Derived: from there they walk to the gate in 28 ticks
	 * (4.63 a block), in which a cow gets 2.5 blocks far (0.088 a tick), so it is still behind them. Cost: the walk there and back.
	 */
	private static final double AWAY = 6;

	/**
	 * What there is around a place.
	 *
	 * @param pen  null when that is no pen
	 * @param none the reply in that case, otherwise null
	 */
	public record Look(Enclosure pen, ToolResult none) {
	}

	/**
	 * Looks what somebody who walks as an animal does gets to from {@code at}.
	 *
	 * @param animals the world for them, in which no gate is a way, open or not
	 * @param gates   for a place with a fence gate, the offset to one of the two places that it is between, otherwise null
	 */
	public static Look around(Grid animals, Pos at, UnaryOperator<Pos> gates) {
		Pos start = animals.nearestPlace(at);
		String place = text(at);
		if (animals.cell(at).kind() == Cell.Kind.UNLOADED) return none(ErrorCode.CANNOT_REACH, place + " is not loaded yet, so its blocks are unknown", null);
		if (!animals.standable(start)) {
			return none(ErrorCode.INVALID_ARGUMENT, "no animal can stand at " + place, "name a block of air right above the ground inside of the fence");
		}
		Region region = Region.around(animals, start, MOST_PLACES);
		Set<Pos> places = region.ticks().keySet();
		if (!region.whole()) return open(place, List.copyOf(places).getLast());
		if (places.stream().flatMap(p -> p.beside().stream()).anyMatch(side -> animals.cell(side).kind() == Cell.Kind.UNLOADED)) {
			return none(ErrorCode.CANNOT_REACH, "a part of what is around " + place + " is not loaded yet, so its blocks are unknown", null);
		}
		List<Gate> all = gates(animals, places, gates);
		Gate around = all.stream().filter(gate -> places.contains(animals.nearestPlace(gate.outside()))).findFirst().orElse(null);
		if (around != null) return open(place, around.outside());
		List<Gate> level = all.stream().filter(gate -> animals.standable(animals.nearestPlace(gate.outside()))).toList();
		return level.isEmpty() ? none(ErrorCode.NOT_ALLOWED, "the fence around " + place + " has no fence gate with a place to stand right in front of it and behind it",
			"break one block of the fence with break_block where the ground is level, place a fence gate there with place_block, such as oak_fence_gate, then call it"
				+ " again") : new Look(new Enclosure(places, level), null);
	}

	/** On a dirt path or the like, the feet are in the block below the one behind the gate. */
	private static List<Gate> gates(Grid animals, Set<Pos> places, UnaryOperator<Pos> gates) {
		List<Gate> found = new ArrayList<>();
		for (Pos p : places) {
			for (Pos side : p.beside()) {
				Pos in = new Pos(p.x() - side.x(), 0, p.z() - side.z());
				for (Pos at : List.of(side, side.up(1))) {
					Pos way = gates.apply(at);
					Gate gate = new Gate(at, in);
					if (way != null && Math.abs(way.x()) == Math.abs(in.x()) && animals.nearestPlace(gate.inside()).equals(p)) found.add(gate);
				}
			}
		}
		return found;
	}

	private static Look open(String place, Pos far) {
		return none(ErrorCode.NOT_ALLOWED, "the fence around " + place + " is not closed, or it is larger than " + MOST_PLACES + " blocks: an animal gets from there to "
			+ text(far), "call inspect_area to find the gap, close it with place_block, such as with an oak_fence, then call it again");
	}

	private static Look none(ErrorCode code, String reason, String hint) {
		return new Look(null, ToolResult.error(code, reason, hint));
	}

	private static String text(Pos pos) {
		return Coords.block(pos.x(), pos.y(), pos.z());
	}

	/**
	 * Whether somebody is in it: on this side of the middle line of the fence with the whole body. Somebody narrow can stand so close to a fence that the
	 * middle of their body is in its block.
	 */
	public boolean holds(Footprint one) {
		int x = (int) Math.floor(one.x());
		int z = (int) Math.floor(one.z());
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				boolean clear = clears(one.x() - x - 0.5, dx, one.half()) && clears(one.z() - z - 0.5, dz, one.half());
				if (clear && isPlace(x + dx, one.y(), z + dz)) return true;
			}
		}
		return false;
	}

	/** @param toward where the place in the pen is from the block that the body is in, or 0 when that is not to this side */
	private static boolean clears(double offMiddle, int toward, double half) {
		return toward == 0 || offMiddle * toward >= half;
	}

	/** Whether there is one below the feet, up to how high one jumps, or half a block above them, as on a slab. */
	private boolean isPlace(int x, double feet, int z) {
		int y = (int) Math.floor(feet);
		return Stream.of(y, y - Body.CLIMB, y + 1).anyMatch(at -> places.contains(new Pos(x, at, z)));
	}

	/**
	 * Where the player can wait in the pen so that an animal on the lead comes in and gets clear of the gate, the best first: it is hidden behind the animal as a
	 * rule, so the best places are off to the side, from where it is not far to one that sees the gate past the animal. Of these, the nearest come first.
	 */
	List<Pos> waitingPlaces(Gate gate) {
		Comparator<Pos> best = Comparator.comparingDouble(p -> Math.max(0, gate.depth(p.x() + 0.5, p.z() + 0.5) - beside(gate, p)));
		return places.stream().filter(p -> comesOn(gate, p)).sorted(best.thenComparing(p -> gate.pos().distance(p)).thenComparing(Pos.UPWARD)).toList();
	}

	/**
	 * The first of them that the player gets to from behind the gate, or null when there is none. Animals get to some where the player does not, such as into
	 * water or onto a hopper.
	 *
	 * @param player the world for them
	 */
	public Pos waitingPlace(Gate gate, Grid player) {
		List<Pos> all = waitingPlaces(gate);
		Pos best = all.stream().filter(player::standable).findFirst().orElse(null);
		if (best == null) return null;
		Set<Pos> reached = new HashSet<>();
		PathFinder.searchAfloat(player, player.nearestPlace(gate.inside()), new Best(Goal.at(best), reached), PathFinder.MAX_VISITED);
		return all.stream().filter(reached::contains).findFirst().orElse(null);
	}

	/**
	 * A place to get to. The search takes note of all others that the player gets to before it, and when they do not get to this one, these are all that there
	 * are, so one search tells of all places. Cost: when the player also gets out of the pen, it can come to its limit before it has seen all of a winding one.
	 */
	private record Best(Goal place, Set<Pos> reached) implements PathFinder.Target {
		@Override
		public boolean reachedAt(Pos p) {
			reached.add(p);
			return place.reachedAt(p);
		}

		@Override
		public double distance(Pos p) {
			return place.distance(p);
		}

		@Override
		public double estimate(Pos p) {
			return place.estimate(p);
		}

		@Override
		public double aside(Pos start, Pos p) {
			return place.aside(start, p);
		}
	}

	/** Whether an animal that gets into the gate goes on until it is clear of it when the player is in that place. */
	private static boolean comesOn(Gate gate, Pos place) {
		// Where it is when it gets into the block of the gate.
		double x = gate.pos().x() + 0.5 * (1 - gate.in().x());
		double z = gate.pos().z() + 0.5 * (1 - gate.in().z());
		Pos to = toward(x, z, gate.pos().y(), place);
		return gate.depth(to.x() + 0.5, to.z() + 0.5) > 0 && gate.pos().stepsToColumn(to) >= COMES_ON;
	}

	/** The block toward which an animal at x, z walks when the player is in that place, see {@link #FOLLOWS}. */
	static Pos toward(double x, double z, int y, Pos place) {
		double dx = place.x() + 0.5 - x;
		double dz = place.z() + 0.5 - z;
		double part = 1 - FOLLOWS / Math.max(FOLLOWS, Math.hypot(dx, dz));
		return new Pos((int) Math.floor(x + part * dx), y, (int) Math.floor(z + part * dz));
	}

	/** How many blocks beside the middle line of the gate. */
	static int beside(Gate gate, Pos place) {
		return Math.abs((place.x() - gate.pos().x()) * gate.in().z() + (place.z() - gate.pos().z()) * gate.in().x());
	}

	/** Where the player takes the lead off, the best first: far enough from the gate for them to get back to it before the animal does, or as far as it goes. */
	public List<Pos> farPlaces(Gate gate) {
		return places.stream().sorted(Comparator.comparingDouble((Pos p) -> Math.abs(Math.min(0, gate.pos().distance(p) - AWAY)))
			.thenComparing(p -> gate.pos().distance(p)).thenComparing(Pos.UPWARD)).toList();
	}
}
