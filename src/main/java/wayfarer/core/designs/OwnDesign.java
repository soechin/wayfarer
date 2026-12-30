package wayfarer.core.designs;

import wayfarer.core.building.Blueprint;
import wayfarer.core.notes.Notes;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A design that the AI writes down with {@code write_design}, to build it at another time or in another place. It becomes a file such as those of the user.
 *
 * @param name    of the file
 * @param designs what each of its parts builds
 */
public record OwnDesign(String name, List<Blueprint> designs) {
	/** Where these are, in the folder of the game. Not beside those of the user, so that the AI can never write over one of theirs. */
	public static final String FOLDER = "wayfarer/saved_designs";
	/** Nothing in a name can lead to another place on the disk, or stand for two files where capitals do not count. Design choice: as long as that of a note. */
	private static final Pattern NAME = Pattern.compile("[a-z0-9_]{1," + Notes.MAX_NAME + "}\\.txt");

	/** Why no file can have this name, or null. */
	public static ToolResult nameRefusal(String name) {
		return NAME.matcher(name).matches() ? null : ToolResult.error(ErrorCode.INVALID_ARGUMENT, "the name of a design that you write has 1 to " + Notes.MAX_NAME
			+ " small letters from a to z, digits and _, and then .txt", "write one such as small_house.txt");
	}

	/** Reads what is to be in the file, so that nothing is saved that cannot be read again. Whether there are such blocks, only the game knows. */
	public static OwnDesign read(String name, String text) throws Unreadable {
		return new OwnDesign(name, DesignFile.read(text).designs());
	}

	/** The error when there is one with this name, which may be all that is left of a building, or changed by the user. */
	public ToolResult taken() {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is a saved design \"" + name + "\" already", "give another name, or replace=true to write this one in its place");
	}

	/** @param replaced whether another one had this name */
	public ToolResult written(boolean replaced) {
		return ToolResult.ok(DesignReport.size(Kv.of("OK").quote("design", name).put("parts", designs.size()), designs).put("replaced", replaced ? true : null)
			.quote("hint", "to build it, call build_design with this design; its x, y and z are added to each position").toString());
	}
}
