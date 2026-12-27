package wayfarer.core.designs;

import wayfarer.core.building.Blueprint;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A file that the user has put into the folder for designs. Its lines are those that {@code build} takes. Lines that begin with {@code #} say something about
 * the design, and the headings {@code # build 1}, {@code # build 2} and so on divide it into parts, because a call builds only so many blocks. A file
 * without them is one part.
 *
 * @param about what the user has written about all of it, or null
 */
public record DesignFile(String about, List<DesignPart> parts) {
	private static final String MARK = "#";
	/** What stands behind the number is about the part. */
	private static final Pattern HEADING = Pattern.compile("#\\s*build\\s+(\\d{1,8})\\b(.*)");

	/** Reads the headings and what the lines between them say about the design. Whether the rest can be built, only {@link DesignPart#design} says. */
	public static DesignFile read(String text) throws Unreadable {
		List<String> lines = text.lines().map(String::strip).toList();
		List<Integer> headings = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			Matcher heading = HEADING.matcher(lines.get(i));
			if (!heading.matches()) continue;
			int next = headings.size() + 1;
			if (Integer.parseInt(heading.group(1)) != next) {
				throw new Unreadable("line " + (i + 1) + ": this is the heading of build " + heading.group(1) + ", and build " + next + " comes next",
					"number the headings one after the other, beginning with # build 1");
			}
			headings.add(i);
		}
		if (headings.isEmpty()) return new DesignFile(about(lines), List.of(part(1, lines, 0, lines.size(), null)));
		List<String> before = lines.subList(0, headings.getFirst());
		for (int i = 0; i < before.size(); i++) {
			if (!before.get(i).isEmpty() && !before.get(i).startsWith(MARK)) {
				throw new Unreadable("line " + (i + 1) + ": this stands before the heading # build 1", "write all blocks below a heading");
			}
		}
		List<DesignPart> parts = new ArrayList<>();
		for (int i = 0; i < headings.size(); i++) {
			int from = headings.get(i);
			int to = i + 1 < headings.size() ? headings.get(i + 1) : lines.size();
			parts.add(part(i + 1, lines, from, to, about(lines.subList(from, to))));
		}
		return new DesignFile(about(before), List.copyOf(parts));
	}

	/** What each part builds, see {@link DesignPart#design}. */
	List<Blueprint> designs() throws Unreadable {
		List<Blueprint> designs = new ArrayList<>();
		for (DesignPart part : parts) designs.add(part.design());
		return designs;
	}

	/** @param to the index of the first line behind it */
	private static DesignPart part(int number, List<String> lines, int from, int to, String about) {
		String text = lines.subList(from, to).stream().map(line -> line.startsWith(MARK) ? "" : line).collect(Collectors.joining("\n"));
		return new DesignPart(number, from + 1, to, about, text);
	}

	/** What these lines say about the design, or null when they say nothing. */
	private static String about(List<String> lines) {
		String about = lines.stream().filter(line -> line.startsWith(MARK)).map(line -> {
			Matcher heading = HEADING.matcher(line);
			return heading.matches() ? heading.group(2).replaceFirst("^[\\s:.-]+", "") : line.replaceFirst("^#+\\s*", "");
		}).filter(line -> !line.isEmpty()).collect(Collectors.joining(" / "));
		return about.isEmpty() ? null : about;
	}
}
