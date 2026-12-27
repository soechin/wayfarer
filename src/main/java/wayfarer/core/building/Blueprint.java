package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader;
import wayfarer.core.observe.AreaReader.Entry;
import wayfarer.core.observe.Box;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What the AI wants to be built: which block goes where. Two are equal when the same blocks go to the same places, however that is written. */
public final class Blueprint {
	private final List<Entry> entries;
	private final SortedMap<Pos, WantedBlock> blocks = new TreeMap<>(Pos.UPWARD);
	/** The second halves of doors and beds that are named although they come with the first ones, as in a reply of {@code inspect_area}. */
	private final SortedMap<Pos, WantedBlock> seconds = new TreeMap<>(Pos.UPWARD);
	/** Where the second half of a door or a bed comes, with the place of its first one. */
	private final Map<Pos, Pos> comes = new HashMap<>();
	/** The places that are to stay open, and that no block has taken after that. */
	private final Set<Pos> open = new HashSet<>();

	/**
	 * What has come of a text.
	 *
	 * @param refusal why there is no {@code design}, or null
	 * @param line    the line of the text that the refusal is about, or 0, see {@link AreaReader.Reading}
	 */
	public record Reading(ToolResult refusal, Blueprint design, int line) {
	}

	private Blueprint(List<Entry> entries) {
		this.entries = entries;
		for (Entry entry : entries) entry.places().sorted(Halves.firstOnesFirst(entry.block())).forEach(place -> put(place, entry));
		blocks.forEach((place, block) -> {
			Pos second = Halves.second(place, block);
			if (second != null) comes.putIfAbsent(second, place);
		});
	}

	/** Reads what the AI has written, see {@link AreaReader}. Where two entries name the same place, the later one counts. */
	public static Reading read(String text) {
		AreaReader.Reading read = AreaReader.read(text);
		if (read.refusal() != null) return new Reading(read.refusal(), null, read.line());
		Blueprint design = new Blueprint(read.entries());
		ToolResult refusal = design.refusal();
		return new Reading(refusal, refusal == null ? design : null, 0);
	}

	/** The same design so many blocks farther to the east, up and south, or null when that is farther away than any place in the world. */
	public Blueprint moved(int x, int y, int z) {
		List<Entry> moved = new ArrayList<>();
		for (Entry entry : entries) {
			List<Box> boxes = entry.boxes().stream().map(box -> box.moved(x, y, z)).toList();
			if (boxes.contains(null)) return null;
			moved.add(new Entry(entry.block(), boxes));
		}
		return new Blueprint(moved);
	}

	private void put(Pos place, Entry entry) {
		WantedBlock block = entry.block();
		blocks.remove(place);
		seconds.remove(place);
		if (entry.isOpen()) {
			open.add(place);
			return;
		}
		open.remove(place);
		if (Halves.isSecond(block.id(), block.state())) {
			seconds.put(place, block);
			return;
		}
		// Whoever names both places of a door in one range means one door.
		Pos first = Halves.first(place, block);
		if (first != null && block.equals(blocks.get(first))) return;
		blocks.put(place, block);
		Pos second = Halves.second(place, block);
		if (second != null) {
			blocks.remove(second);
			open.remove(second);
		}
	}

	private ToolResult refusal() {
		for (Map.Entry<Pos, WantedBlock> second : seconds.entrySet()) {
			Pos place = second.getKey();
			WantedBlock block = second.getValue();
			if (!Halves.isFirstNamed(place, block, blocks)) return Halves.alone(place, block);
		}
		for (Map.Entry<Pos, WantedBlock> block : blocks.entrySet()) {
			Pos second = Halves.second(block.getKey(), block.getValue());
			if (second == null) continue;
			if (open.contains(second)) return Halves.halfOpen(block.getKey(), block.getValue(), second);
			Pos other = blocks.containsKey(second) ? second : comes.get(second);
			if (!other.equals(block.getKey())) return Halves.crossed(block.getKey(), block.getValue(), second, other, blocks.get(other));
		}
		return blocks.isEmpty() ? ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no block is left, because later lines leave all of its places open",
			"write the lines with open before those of what goes into these places") : null;
	}

	/** The blocks to place, in the order in which that is to be done: layer by layer, from the bottom up. */
	public Map<Pos, WantedBlock> blocks() {
		return Collections.unmodifiableMap(blocks);
	}

	/**
	 * The places of each box that the AI has written, without those that get another block or none. A place that is in several of them comes only once.
	 */
	List<List<Pos>> written() {
		Set<Pos> told = new HashSet<>();
		return entries.stream().flatMap(entry -> entry.boxes().stream().map(box -> box.blocks()
			.filter(place -> entry.block().equals(blocks.get(place)) && told.add(place)).toList())).filter(places -> !places.isEmpty()).toList();
	}

	/** Whether a block takes that place, be it only with its second half. */
	public boolean takes(Pos place) {
		return blocks.containsKey(place) || comes.containsKey(place);
	}

	/** The places that the block at {@code place} takes: that one, and the one of its second half when it has one. */
	public List<Pos> places(Pos place) {
		Pos second = Halves.second(place, blocks.get(place));
		return second == null ? List.of(place) : List.of(place, second);
	}

	/** Whether it says of each of these places which block is to be there, or that it is to stay open. */
	boolean names(Set<Pos> places) {
		return entries.stream().flatMap(Entry::places).collect(Collectors.toSet()).containsAll(places);
	}

	/** The smallest box with all of them in it. */
	public Box box() {
		return around(blocks.keySet());
	}

	/** The same with the second halves of doors and beds as well. */
	public Box boxWithHalves() {
		return around(Stream.concat(blocks.keySet().stream(), comes.keySet().stream()).toList());
	}

	private static Box around(Collection<Pos> places) {
		IntSummaryStatistics x = places.stream().mapToInt(Pos::x).summaryStatistics();
		IntSummaryStatistics y = places.stream().mapToInt(Pos::y).summaryStatistics();
		IntSummaryStatistics z = places.stream().mapToInt(Pos::z).summaryStatistics();
		return new Box(x.getMin(), y.getMin(), z.getMin(), x.getMax(), y.getMax(), z.getMax());
	}

	/** What the AI has written, with a line for each entry, as it can be read again. */
	public List<String> lines() {
		return entries.stream().map(Entry::text).toList();
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof Blueprint design && blocks.equals(design.blocks);
	}

	@Override
	public int hashCode() {
		return blocks.hashCode();
	}
}
