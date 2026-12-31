package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaList;
import wayfarer.core.observe.Box;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The commands with which the blocks of a design come into their places: one for each box that the design has. Only the places that need a block are in them,
 * so where something stays that is there already, a box becomes several.
 */
public final class FillCommands {
	/**
	 * How a block comes into its place.
	 *
	 * @param block  as commands have it, such as {@code minecraft:oak_stairs[facing=east]}
	 * @param second the same for the second half, as of a door, a bed or a tall plant, or null when it has none
	 * @param way    from the first half to the second one, or null
	 */
	public record Put(String block, String second, Pos way) {
	}

	/**
	 * One command.
	 *
	 * @param places those of the design that get their block with it; the second halves are not named
	 */
	public record Command(String text, List<Pos> places) {
	}

	/** The places that have not had their turn yet, in the order of the design: those of each box that it has, or of a box that was one too many before. */
	private final Deque<List<Pos>> left = new ArrayDeque<>();

	/** @param chosen the places that are to get their blocks */
	public FillCommands(Blueprint design, Predicate<Pos> chosen) {
		for (List<Pos> written : design.written()) left.add(written.stream().filter(chosen).toList());
	}

	/**
	 * The next commands, in the order of the design, or none when no place is left that gets a block. A place has its turn only once, unless its box was one too many.
	 *
	 * @param puts what comes to a place now, or null when nothing does. It is asked only when it is the turn of the place, because what is there and around it changes meanwhile
	 * @param most how many boxes at most
	 */
	public List<Command> next(Function<Pos, Put> puts, int most) {
		List<Command> commands = new ArrayList<>();
		int room = most;
		while (room > 0 && !left.isEmpty()) {
			Map<Put, List<Pos>> same = new LinkedHashMap<>();
			for (Pos place : left.removeFirst()) {
				Put put = puts.apply(place);
				if (put != null) same.computeIfAbsent(put, _ -> new ArrayList<>()).add(place);
			}
			Deque<List<Pos>> tooMany = new ArrayDeque<>();
			for (Map.Entry<Put, List<Pos>> each : same.entrySet()) {
				for (Box box : AreaList.joined(each.getValue())) {
					if (room-- > 0) add(commands, each.getKey(), box);
					else tooMany.push(box.blocks().toList());
				}
			}
			tooMany.forEach(left::push);
		}
		return commands;
	}

	private static void add(List<Command> commands, Put put, Box box) {
		List<Pos> places = box.blocks().toList();
		commands.add(new Command(text(box, put.block()), places));
		if (put.second() == null) return;
		commands.add(new Command(text(box.moved(put.way().x(), put.way().y(), put.way().z()), put.second()), places));
	}

	/** The command that puts the block into each place of the box. */
	private static String text(Box box, String block) {
		String from = box.x1() + " " + box.y1() + " " + box.z1();
		String to = box.x2() + " " + box.y2() + " " + box.z2();
		return from.equals(to) ? "setblock " + from + " " + block : "fill " + from + " " + to + " " + block;
	}

	/** The command that takes away what is there. */
	public static String clear(Pos place) {
		return "setblock " + place.x() + " " + place.y() + " " + place.z() + " minecraft:" + AreaList.AIR;
	}
}
