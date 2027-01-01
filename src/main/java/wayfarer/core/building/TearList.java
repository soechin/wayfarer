package wayfarer.core.building;

import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader;
import wayfarer.core.observe.AreaReader.Entry;
import wayfarer.core.observe.Box;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/** What the AI wants to be taken down: which kinds of block go from which places. Lines for the same place add up, because each one names a kind that may go. */
public final class TearList {
	private final List<Entry> entries;
	private final SortedMap<Pos, Set<String>> kinds = new TreeMap<>(Pos.UPWARD);
	/** The places in which everything is to stay, unless a later line names something there, be it with its other half. */
	private final Set<Pos> open = new HashSet<>();

	/** @param refusal why there is no {@code list}, or null */
	public record Reading(ToolResult refusal, TearList list) {
	}

	private TearList(List<Entry> entries) {
		this.entries = entries;
		for (Entry entry : entries) entry.places().forEach(place -> put(place, entry));
	}

	private void put(Pos place, Entry entry) {
		if (entry.isOpen()) {
			kinds.remove(place);
			open.add(place);
			return;
		}
		WantedBlock block = entry.block();
		kinds.computeIfAbsent(place, _ -> new HashSet<>()).add(block.id());
		open.remove(place);
		Pos other = otherHalf(place, block.id(), block.state());
		if (other != null) open.remove(other);
	}

	/** Reads what the AI has written, see {@link AreaReader}. How a block stands does not matter. */
	public static Reading read(String text) {
		AreaReader.Reading read = AreaReader.readKinds(text);
		if (read.refusal() != null) return new Reading(read.refusal(), null);
		TearList list = new TearList(read.entries());
		if (!list.kinds.isEmpty()) return new Reading(null, list);
		return new Reading(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "no block is left, because later lines leave all of its places open",
			"write the lines with open only for places in which every block is to stay"), null);
	}

	/** The ids of all kinds that are named. */
	public List<String> ids() {
		return entries.stream().filter(entry -> !entry.isOpen()).map(entry -> entry.block().id()).distinct().toList();
	}

	/** Where something may go, from the bottom up. */
	public Set<Pos> places() {
		return Collections.unmodifiableSet(kinds.keySet());
	}

	/**
	 * Whether a block may go from there.
	 *
	 * @param id   of the block that is there
	 * @param item id of the item that places it, which can differ, such as {@code torch} for {@code wall_torch}
	 */
	public boolean names(Pos place, String id, String item) {
		Set<String> named = kinds.getOrDefault(place, Set.of());
		return named.contains(id) || named.contains(item);
	}

	/** Whether the AI wants everything to stay there. So a door or a bed stays when that holds for one of its halves. */
	public boolean leavesOpen(Pos place) {
		return open.contains(place);
	}

	/** The smallest box with all of them in it. */
	public Box box() {
		IntSummaryStatistics x = places().stream().mapToInt(Pos::x).summaryStatistics();
		IntSummaryStatistics z = places().stream().mapToInt(Pos::z).summaryStatistics();
		return new Box(x.getMin(), kinds.firstKey().y(), z.getMin(), x.getMax(), kinds.lastKey().y(), z.getMax());
	}

	/** Whether the block is the half of a door or a bed that comes off with the other one. */
	public static boolean isSecondHalf(String id, Map<String, String> state) {
		return Halves.isSecond(id, state);
	}

	/** Where the other half of a door or a bed is, or null when the block at {@code place} is neither. */
	public static Pos otherHalf(Pos place, String id, Map<String, String> state) {
		WantedBlock block = new WantedBlock(id, state);
		return Halves.isSecond(id, state) ? Halves.first(place, block) : Halves.second(place, block);
	}
}
