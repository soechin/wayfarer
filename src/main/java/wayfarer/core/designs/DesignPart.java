package wayfarer.core.designs;

import wayfarer.core.building.Blueprint;

/**
 * What one call builds of a file.
 *
 * @param number from 1 on
 * @param first  its first line in the file, from 1 on
 * @param last   its last line there
 * @param about  what the user has written about it, or null
 * @param text   its lines without those about it, which are empty here, so that each line keeps its number
 */
public record DesignPart(int number, int first, int last, String about, String text) {
	/** Which block goes where, with the positions that are in the file. */
	public Blueprint design() throws Unreadable {
		Blueprint.Reading read = Blueprint.read(text);
		if (read.refusal() == null) return read.design();
		throw new Unreadable((read.line() > 0 ? "line " + (first + read.line() - 1) : where()) + ": " + read.refusal().reason(), read.refusal().hint());
	}

	/** Where it is in the file. */
	String where() {
		return "part " + number + " in lines " + first + " to " + last;
	}
}
