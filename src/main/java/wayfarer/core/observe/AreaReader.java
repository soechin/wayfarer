package wayfarer.core.observe;

import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reads which block is where, in the form in which {@link AreaList} tells it: entries such as {@code stone n=6 at=1..5,64,-3;2,65,-3}, with any white
 * space between the words. What else is in its lines does no harm, so that they can be given back as they are.
 */
public final class AreaReader {
	/**
	 * Vanilla: as many as {@code /fill} changes at once ({@code GameRules.MAX_BLOCK_MODIFICATIONS}). It bounds the work of looking at all of them. Cost: a larger
	 * area takes several calls.
	 */
	public static final int MAX_PLACES = 32_768;
	/** In the place of a block, for places that the entries before are to leave alone. */
	private static final String OPEN = "open";
	private static final String EXAMPLE = "cobblestone at=10..18,64..69,-5..3";
	private static final String POSITION_HINT = "write x,y,z without spaces, each a whole number or a range from..to, and ; between positions, such as at=10..18,64,-5;12,70,0";

	/**
	 * What is in brackets belongs to one word, as in {@code oak_stairs[facing=east, half=top]}. Possessive, because otherwise
	 * a long word would overflow the stack.
	 */
	private static final Pattern WORD = Pattern.compile("(?:\\[[^\\[\\]]*]|\\S)++");
	/** Vanilla: the characters of an id ({@code Identifier.validPathChar}), and the colon behind the name of another mod. */
	private static final Pattern ID = Pattern.compile("[a-z0-9_.:/-]+");
	private static final Pattern NUMBERS = Pattern.compile("[-\\d.,;]+");
	/** Derived: no place in the world needs more than 8 digits, because its border is at most 29,999,984 blocks away. */
	public static final int MAX_NUMBER = 99_999_999;
	/** With as many digits as {@link #MAX_NUMBER} has. */
	private static final String RANGE = "(-?\\d{1,8})(?:\\.\\.(-?\\d{1,8}))?";
	private static final Pattern POSITION = Pattern.compile(RANGE + "," + RANGE + "," + RANGE);

	/** One kind of block and where it is. */
	public record Entry(WantedBlock block, List<Box> boxes) {
		/** Whether it takes these places out of the entries before it, instead of naming a block. */
		public boolean isOpen() {
			return block.id().equals(OPEN);
		}

		/** The places one by one, those of each box from the bottom up. */
		public Stream<Pos> places() {
			return boxes.stream().flatMap(Box::blocks);
		}

		/** As it can be read again. */
		public String text() {
			return block.describe(block.id(), block.state()) + " at=" + Box.text(boxes);
		}
	}

	/**
	 * What has come of a text.
	 *
	 * @param refusal why the text cannot be read, or null; then there are {@code entries}
	 * @param line    the line of the text that the refusal is about, from 1 on, or 0 when it is not about a single one
	 */
	public record Reading(ToolResult refusal, List<Entry> entries, int line) {
	}

	private static final class Refused extends Exception {
		private static final long serialVersionUID = 1L;
		private final transient ToolResult answer;

		Refused(String reason, String hint) {
			super(reason);
			answer = ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
		}
	}

	private final String text;
	/** See {@link #readKinds}. */
	private final boolean addUp;
	/** Where the word begins that is being read, or -1 when it is about all of them. */
	private int at = -1;

	private AreaReader(String text, boolean addUp) {
		this.text = text;
		this.addUp = addUp;
	}

	/** Whether that is written like the id of something, so that nothing in it can look like another part of a line. */
	public static boolean isId(String text) {
		return ID.matcher(text).matches();
	}

	/** Reads all entries, in the order in which they are written. Whether there are such blocks, only the game knows. */
	public static Reading read(String text) {
		return read(text, false);
	}

	/**
	 * Like {@link #read(String)}, for lines that add up: each one names a kind of block that may be there. So the places of a box that several lines name are
	 * looked at once, and count once.
	 */
	public static Reading readKinds(String text) {
		return read(text, true);
	}

	private static Reading read(String text, boolean addUp) {
		AreaReader reader = new AreaReader(text, addUp);
		try {
			return new Reading(null, reader.entries(), 0);
		} catch (Refused why) {
			return new Reading(why.answer, null, reader.line());
		}
	}

	private int line() {
		return at < 0 ? 0 : 1 + (int) text.substring(0, at).chars().filter(letter -> letter == '\n').count();
	}

	private List<Entry> entries() throws Refused {
		List<Entry> entries = new ArrayList<>();
		// The one whose places come next, or null.
		WantedBlock block = null;
		int blockAt = -1;
		for (MatchResult found : WORD.matcher(text).results().toList()) {
			String word = found.group();
			// A ; can also stand alone between two positions, or at the end of a line.
			if (word.equals("-") || word.startsWith("n=") || word.matches(";+")) continue;
			at = found.start();
			if (word.startsWith("at=")) {
				if (block == null) {
					throw new Refused(word.split(";")[0] + " has no block in front of it", "write the block and then all of its places in one word, such as " + EXAMPLE);
				}
				entries.add(new Entry(block, boxes(word.substring("at=".length()))));
				block = null;
			} else {
				if (block != null) throw noPlaces(block, blockAt);
				block = block(word);
				blockAt = at;
			}
		}
		if (block != null) throw noPlaces(block, blockAt);
		at = -1;
		if (entries.isEmpty()) throw new Refused("no block is named", "write one line for each kind of block, such as " + EXAMPLE);
		Stream<Box> boxes = entries.stream().flatMap(entry -> entry.boxes().stream());
		double places = (addUp ? boxes.distinct() : boxes).mapToDouble(Box::size).sum();
		if (places <= MAX_PLACES) return entries;
		throw new Refused("there are " + (long) places + " places in all lines together" + (addUp ? ", with each box counted once" : "") + ", and at most " + MAX_PLACES + " are allowed",
			"make a part of it with each call, such as one storey");
	}

	/** @param begins where it is in the text */
	private Refused noPlaces(WantedBlock block, int begins) {
		at = begins;
		return new Refused(block.id() + " has no at= behind it", "write where it goes, such as " + block.id() + " at=10..18,64,-5");
	}

	private static WantedBlock block(String word) throws Refused {
		if (NUMBERS.matcher(word).matches()) {
			throw new Refused(word.replaceFirst("^;+", "").split(";")[0] + " stands alone", "write all positions of a block behind its at= without spaces, such as at=10..18,64,-5;12,70,0");
		}
		// A line of a list can begin with a dash, and there can be a line break in brackets.
		WantedBlock block = WantedBlock.parse(word.replaceFirst("^-", "").replaceAll("\\s", " "));
		if (block == null || !isId(block.id())) {
			throw new Refused(word + " is not written like a block", "write its id in small letters, such as " + EXAMPLE + ", and how it stands in brackets, such as oak_stairs[facing=east]");
		}
		if (block.id().equals(AreaList.AIR)) {
			throw new Refused("air is no block", "leave it out; for places where the lines before it are to change nothing, write open instead of air, such as open at=11..17,65..68,-4..2;"
				+ " to take away what is there, call break_block for a single block, level_ground for ground, tear_down for what somebody has built");
		}
		return block;
	}

	private static List<Box> boxes(String positions) throws Refused {
		List<Box> boxes = new ArrayList<>();
		for (String position : Arrays.stream(positions.split(";")).filter(position -> !position.isEmpty()).toList()) {
			Matcher parts = POSITION.matcher(position);
			if (!parts.matches()) throw new Refused(position + " is no position", POSITION_HINT);
			boxes.add(Box.between(from(parts, 1), from(parts, 3), from(parts, 5), to(parts, 1), to(parts, 3), to(parts, 5)));
		}
		if (boxes.isEmpty()) throw new Refused("an at= has no position", POSITION_HINT);
		return boxes;
	}

	private static int from(Matcher parts, int group) {
		return Integer.parseInt(parts.group(group));
	}

	/** The other end of the range, or the same number when it is none. */
	private static int to(Matcher parts, int group) {
		return parts.group(group + 1) == null ? from(parts, group) : from(parts, group + 1);
	}
}
