package wayfarer.core.designs;

import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Collection;
import java.util.List;
import java.util.SortedMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The names of all designs that there are, and what the AI cannot mean by one. The AI gets at a file only when it gives one of these
 * names, so nothing that it writes becomes a path.
 *
 * @param files   those that belong to no other
 * @param folders the name of each folder, whose files belong together, with the names of these files, such as {@code school/library.txt}
 */
public record Designs(List<String> files, SortedMap<String, List<String>> folders) {
	/** Where the user puts theirs, in the folder of the game. Those that the AI writes are in {@link OwnDesign#FOLDER}. */
	public static final String FOLDER = "wayfarer/designs";
	/** Where that is, in words for the user. */
	static final String PLACE = FOLDER + " in the folder of the game";

	/** Why no part of that design can be built, or null when it is a file. */
	public ToolResult refusal(String name) {
		if (files.contains(name) || folders.values().stream().anyMatch(names -> names.contains(name))) return null;
		List<String> inside = folders.get(name);
		if (inside != null) {
			return refused("\"" + name + "\" is a folder with " + inside.size() + (inside.size() == 1 ? " file" : " files") + ", and a call builds a part of one file",
				"call read_design with it to see them, then call build_design with one of them");
		}
		List<String> all = Stream.concat(folders.values().stream().flatMap(Collection::stream), files.stream()).toList();
		if (all.isEmpty()) return refused("there is no design in " + PLACE, "ask the user to put the file with the design there, whose name must end in .txt");
		return refused("there is no design \"" + name + "\"", "give one of these names: "
			+ all.stream().limit(DesignReport.MAX_LINES).map(known -> "\"" + known + "\"").collect(Collectors.joining(", "))
			+ (all.size() > DesignReport.MAX_LINES ? ", or one of " + (all.size() - DesignReport.MAX_LINES) + " more" : ""));
	}

	/**
	 * Why the AI cannot mean these arguments of {@code read_design} together, or null.
	 *
	 * @param name null for all designs
	 * @param part null for all parts
	 */
	public ToolResult refusal(String name, Integer part) {
		if (name == null) return part == null ? null : refused("part is a part of one design, and design is missing", "give design as well, or leave part out to see all designs");
		if (!folders.containsKey(name)) return refusal(name);
		return part == null ? null : refused("part is a part of one file, and \"" + name + "\" is a folder", "leave part out to see its files");
	}

	/**
	 * Why a file has no such part, or null.
	 *
	 * @param part  null when the AI has not said which
	 * @param parts how many there are
	 */
	public static ToolResult partRefusal(String name, Integer part, int parts) {
		if (part == null) {
			return parts == 1 ? null : refused("\"" + name + "\" has " + parts + " parts, and part is missing", "begin with part=1, and when it is finished, go on with the next one");
		}
		if (part >= 1 && part <= parts) return null;
		return refused("\"" + name + "\" has no part " + part, parts == 1 ? "leave part out: the file has only one" : "give a number from 1 to " + parts);
	}

	private static ToolResult refused(String reason, String hint) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason, hint);
	}
}
