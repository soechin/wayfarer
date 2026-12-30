package wayfarer.core.observe;

import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** A box of whole blocks, from its lowest corner to its highest one, which both belong to it. A single place is one, too. */
public record Box(int x1, int y1, int z1, int x2, int y2, int z2) {
	/**
	 * Design choice: 10 by 10 by 10, enough for a hut or a stretch of a tunnel. Measured with a temporary game test for three shapes of 1000
	 * to 1024 blocks, at 694 places in random terrain of the overworld and the nether and at 6,966 in and around seven kinds of structures:
	 * half of the replies had at most 2,000 characters, 99 of 100 at most 7,000, and the longest 9,000. Without any equal neighbors they get
	 * 18,000 characters long (AreaListTest), unless hundreds of different blocks stand there. Claude Code puts what is over 50,000 characters
	 * or 25,000 tokens into a file (code.claude.com/docs/en/mcp), which the AI cannot read here. Cost: more takes several calls.
	 */
	public static final int MAX_BLOCKS = 1000;

	/** The box between two corners. In each direction either of them can be the lower one. */
	public static Box between(int x1, int y1, int z1, int x2, int y2, int z2) {
		return new Box(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2), Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
	}

	/** Why the AI cannot look at all of it at once, or null if it can, because it has at most so many blocks. */
	public ToolResult refusal(int most) {
		if (size() <= most) return null;
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "a box of " + length(x1, x2) + " by " + length(y1, y2) + " by " + length(z1, z2)
			+ " has more than " + most + " blocks", "call it once for each part of the box");
	}

	/** How many places it has. That can be too many for a long. */
	double size() {
		return (double) length(x1, x2) * length(y1, y2) * length(z1, z2);
	}

	/** Whether the two have a place in common. */
	public boolean overlaps(Box other) {
		return x1 <= other.x2 && other.x1 <= x2 && y1 <= other.y2 && other.y1 <= y2 && z1 <= other.z2 && other.z1 <= z2;
	}

	/** Its places one by one: from the bottom up, there from north to south, and there from west to east. */
	List<Box> places() {
		return IntStream.rangeClosed(y1, y2).boxed().flatMap(y -> IntStream.rangeClosed(z1, z2).boxed()
			.flatMap(z -> IntStream.rangeClosed(x1, x2).mapToObj(x -> new Box(x, y, z, x, y, z)))).toList();
	}

	/** The same as positions. */
	public Stream<Pos> blocks() {
		return places().stream().map(place -> new Pos(place.x1, place.y1, place.z1));
	}

	/** The places right behind it to the east, up or south: a box that is one block thick. One of the three is 1, the others are 0. */
	Box beside(int dx, int dy, int dz) {
		return new Box(dx == 0 ? x1 : x2 + 1, dy == 0 ? y1 : y2 + 1, dz == 0 ? z1 : z2 + 1, x2 + dx, y2 + dy, z2 + dz);
	}

	/** This one together with the one right {@link #beside} it. */
	Box with(Box beside) {
		return new Box(x1, y1, z1, beside.x2, beside.y2, beside.z2);
	}

	/** The smallest box with both of them in it. */
	public Box around(Box other) {
		return new Box(Math.min(x1, other.x1), Math.min(y1, other.y1), Math.min(z1, other.z1), Math.max(x2, other.x2), Math.max(y2, other.y2), Math.max(z2, other.z2));
	}

	/** The same box so many blocks farther to the east, up and south, or null when a number would become larger than {@link AreaReader#MAX_NUMBER}. */
	public Box moved(int x, int y, int z) {
		if (isFar(x1, x) || isFar(x2, x) || isFar(y1, y) || isFar(y2, y) || isFar(z1, z) || isFar(z2, z)) return null;
		return new Box(x1 + x, y1 + y, z1 + z, x2 + x, y2 + y, z2 + z);
	}

	private static boolean isFar(int from, int by) {
		return Math.abs((long) from + by) > AreaReader.MAX_NUMBER;
	}

	/** As a position, with a range where it is longer than one block: {@code 1..5,64,-3}. */
	public String text() {
		return range(x1, x2) + "," + range(y1, y2) + "," + range(z1, z2);
	}

	/** Several of them, as they stand behind {@code at=}. */
	public static String text(List<Box> boxes) {
		return boxes.stream().map(Box::text).collect(Collectors.joining(";"));
	}

	private static String range(int from, int to) {
		return from == to ? String.valueOf(from) : from + ".." + to;
	}

	private static long length(int from, int to) {
		return (long) to - from + 1;
	}
}
