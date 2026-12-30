package wayfarer.core.designs;

import wayfarer.core.building.Blueprint;
import wayfarer.core.observe.Box;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ForeignText;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** What {@code read_design} tells. All positions are those in the file. */
public final class DesignReport {
	/**
	 * Design choice: how many files or parts a reply lists. With names and texts as long as they get that is about 45,000 characters, less than what Claude Code
	 * puts into a file ({@link Box#MAX_BLOCKS}); an estimate with 300 for each line. The largest file of a whole school has 85 parts. Cost: of more, the
	 * AI is only told that there are more.
	 */
	static final int MAX_LINES = 150;
	/** Design choice: how many kinds of blocks a line about a part names, those with the most blocks first. Cost: of the others only the number is told. */
	static final int MAX_KINDS = 5;
	/** Design choice: how many characters of what a file says about a design its own reply tells. Cost: the rest of a longer text is lost. */
	static final int MAX_ABOUT = 2_000;
	/** Design choice: the same in a list of several, enough for a sentence. Cost: for all of it the AI has to ask for that design. */
	static final int ABOUT_IN_LIST = 100;
	/**
	 * Derived: how many characters of the blocks of a part are told. Claude Code puts what is over 25,000 tokens into a file, which the AI cannot read
	 * ({@link Box#MAX_BLOCKS}). An estimate that was not measured: such lines have more than 1.5 characters for each token. The longest of the 639 parts of a
	 * whole school has 5,040. Cost: the AI does not see the rest of a longer one, but can build it all the same.
	 */
	static final int MAX_TEXT = 30_000;
	private static final String AGAIN = "...";

	/**
	 * A file in a list.
	 *
	 * @param saved whether the AI has written it itself
	 * @param wrong why it cannot be read, or null; then there are the {@code file} and the {@code designs} of its parts
	 */
	public record Listed(String name, boolean saved, String wrong, DesignFile file, List<Blueprint> designs) {
		/** @param text what is in the file */
		public static Listed of(String name, boolean saved, String text) {
			try {
				DesignFile file = DesignFile.read(text);
				return new Listed(name, saved, null, file, file.designs());
			} catch (Unreadable e) {
				return unreadable(name, saved, e);
			}
		}

		public static Listed unreadable(String name, boolean saved, Unreadable why) {
			return new Listed(name, saved, why.getMessage(), null, null);
		}

		private String line() {
			Kv line = Kv.of("file").quote("design", name).put("saved", saved ? true : null);
			if (wrong != null) return line.quote("unreadable", wrong).toString();
			return size(line.put("parts", file.parts().size()), designs).quote("about", cut(file.about(), ABOUT_IN_LIST)).toString();
		}
	}

	private DesignReport() {
	}

	/** All that there is. */
	public static ToolResult all(Designs designs, List<Listed> files) {
		int count = designs.folders().size() + files.size();
		Kv first = Kv.of("OK").put("designs", count).quote("hint", count > 0 ? null : "ask the user to put files with designs into " + Designs.PLACE
			+ "; the name of each must end in .txt. write_design saves one of your own");
		List<String> lines = new ArrayList<>();
		designs.folders().forEach((name, inside) -> lines.add(Kv.of("folder").quote("design", name).put("files", inside.size()).toString()));
		files.forEach(file -> lines.add(file.line()));
		return listed(first, lines);
	}

	/** The files of a folder. */
	public static ToolResult folder(String name, List<Listed> files) {
		List<Blueprint> all = files.stream().filter(file -> file.wrong() == null).flatMap(file -> file.designs().stream()).toList();
		Kv first = Kv.of("OK").quote("design", name).put("files", files.size());
		if (!all.isEmpty()) size(first, all);
		return listed(first.quote("hint", "give build_design the same x, y and z for all of these files, so that they fit together"), files.stream().map(Listed::line).toList());
	}

	/**
	 * The parts of a file.
	 *
	 * @param saved whether the AI has written it itself
	 */
	public static ToolResult file(String name, boolean saved, DesignFile file) {
		List<Blueprint> designs;
		try {
			designs = file.designs();
		} catch (Unreadable e) {
			return e.error(name, saved);
		}
		Kv first = size(Kv.of("OK").quote("design", name).put("parts", designs.size()), designs).quote("about", cut(file.about(), MAX_ABOUT));
		return listed(first, IntStream.range(0, designs.size()).mapToObj(i -> line(file.parts().get(i), designs.get(i))).toList());
	}

	private static String line(DesignPart part, Blueprint design) {
		Map<String, Long> kinds = design.blocks().values().stream().collect(Collectors.groupingBy(WantedBlock::id, Collectors.counting()));
		String most = kinds.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
			.limit(MAX_KINDS).map(kind -> kind.getKey() + ":" + kind.getValue()).collect(Collectors.joining(","));
		return size(Kv.of("part").put("n", part.number()), List.of(design)).put("kinds", most).put("more_kinds", kinds.size() > MAX_KINDS ? kinds.size() - MAX_KINDS : null)
			.quote("about", cut(part.about(), ABOUT_IN_LIST)).toString();
	}

	/**
	 * Which block goes where in one part.
	 *
	 * @param saved whether the AI has written the file itself
	 */
	public static ToolResult part(String name, boolean saved, DesignFile file, DesignPart part) {
		Blueprint design;
		try {
			design = part.design();
		} catch (Unreadable e) {
			return e.error(name, saved);
		}
		List<String> lines = new ArrayList<>();
		int left = MAX_TEXT;
		for (String line : design.lines()) {
			left -= line.length();
			if (left < 0) break;
			lines.add(line);
		}
		Kv first = size(Kv.of("OK").quote("design", name).put("part", part.number()).put("parts", file.parts().size()), List.of(design))
			.put("cut", left < 0 ? true : null).quote("about", cut(part.about(), MAX_ABOUT));
		return ToolResult.ok(first + "\n" + Section.of(Kv.of("blocks"), lines));
	}

	/** How many blocks they have together, and the box around them. */
	static Kv size(Kv line, List<Blueprint> designs) {
		return line.put("blocks", designs.stream().mapToInt(design -> design.blocks().size()).sum())
			.put("at", designs.stream().map(Blueprint::boxWithHalves).reduce(Box::around).orElseThrow().text());
	}

	private static ToolResult listed(Kv first, List<String> lines) {
		first.put("cut", lines.size() > MAX_LINES ? true : null);
		return ToolResult.ok(Section.of(first, lines.stream().limit(MAX_LINES).toList()));
	}

	/** In one line, fit to be quoted, and at most that long. */
	private static String cut(String about, int max) {
		String line = about == null ? "" : ForeignText.quotable(about);
		if (line.isEmpty()) return null;
		return line.codePointCount(0, line.length()) <= max ? line : line.substring(0, line.offsetByCodePoints(0, max)) + AGAIN;
	}
}
