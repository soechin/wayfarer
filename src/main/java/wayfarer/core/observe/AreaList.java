package wayfarer.core.observe;

import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Tells which block is where in a box, one line per kind, in the order in which they are met from the bottom up. Equal neighbors are
 * joined into boxes, so that a floor or a wall is as short as a single block. Of air it tells only how much there is: it is in every
 * place that is not listed.
 */
public final class AreaList {
	public static final String AIR = "air";
	/** Instead of a kind, where the game does not know the block. */
	public static final String NOT_LOADED = "not_loaded";
	/** Instead of a kind, where no block can be. */
	public static final String OUTSIDE_WORLD = "outside_world";
	private static final Set<String> NO_BLOCKS = Set.of(AIR, NOT_LOADED, OUTSIDE_WORLD);

	/** The world, as far as this class has to know it. */
	@FunctionalInterface
	public interface Blocks {
		/** What is there: the kind of block, or one of the words above. */
		String at(int x, int y, int z);
	}

	private AreaList() {
	}

	/** The reply about a box that is not refused. */
	public static String describe(Box area, Blocks blocks) {
		Map<String, List<Box>> kinds = joined(area, blocks);
		List<String> lines = kinds.keySet().stream().filter(kind -> !NO_BLOCKS.contains(kind)).map(kind -> line(kind, kinds.get(kind))).toList();
		String known = Section.of(Kv.of("OK").put("from", Coords.block(area.x1(), area.y1(), area.z1()))
			.put("to", Coords.block(area.x2(), area.y2(), area.z2())).put("air", count(kinds.getOrDefault(AIR, List.of()))), lines);
		return Stream.concat(Stream.of(known), Stream.of(NOT_LOADED, OUTSIDE_WORLD).filter(kinds::containsKey).map(why -> line(why, kinds.get(why))))
			.collect(Collectors.joining("\n"));
	}

	/** Such as {@code stone n=6 at=1..5,64,-3;2,65,-3}. */
	private static String line(String kind, List<Box> boxes) {
		int n = count(boxes);
		return Kv.of(kind).put("n", n > 1 ? n : null).put("at", boxes.stream().map(Box::text).collect(Collectors.joining(";"))).toString();
	}

	private static int count(List<Box> boxes) {
		return boxes.stream().mapToInt(Box::blocks).sum();
	}

	/** The boxes of each kind. No two of them have a place in common. */
	private static Map<String, List<Box>> joined(Box area, Blocks blocks) {
		Map<Box, String> left = new HashMap<>();
		for (Box place : area.places()) left.put(place, blocks.at(place.x1(), place.y1(), place.z1()));
		Map<String, List<Box>> kinds = new LinkedHashMap<>();
		for (Box place : area.places()) {
			String kind = left.get(place);
			if (kind == null) continue;
			Box row = grown(place, 1, 0, 0, kind, left);
			Box layer = grown(row, 0, 0, 1, kind, left);
			Box box = grown(layer, 0, 1, 0, kind, left);
			box.places().forEach(left::remove);
			kinds.computeIfAbsent(kind, _ -> new ArrayList<>()).add(box);
		}
		return kinds;
	}

	/** The box, longer in one direction as far as there is only this kind, and nothing that is in another box already. */
	private static Box grown(Box box, int dx, int dy, int dz, String kind, Map<Box, String> left) {
		Box next = box.beside(dx, dy, dz);
		boolean same = next.places().stream().allMatch(place -> kind.equals(left.get(place)));
		return same ? grown(box.with(next), dx, dy, dz, kind, left) : box;
	}
}
