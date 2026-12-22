package wayfarer.gametest;

import wayfarer.core.nav.Pos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The map in {@code maze.txt}: five floors, each drawn from above with north at the top. A character stands for a column
 * of four blocks, the height of a floor, so the space above a floor ends at the next one. Places are named by their
 * floor and letter, such as {@code 0A}.
 */
final class Maze {
	private static final String FILE = "/maze.txt";
	private static final int FLOOR_HEIGHT = 4;

	/** A block of the maze, as written in a {@code /setblock} command. */
	record Block(Pos pos, String state) {
	}

	private final List<Block> blocks = new ArrayList<>();
	private final Map<String, Pos> places = new HashMap<>();

	/** Reads the map; {@code corner} is the lowest block in the north-west. */
	Maze(Pos corner) {
		// Parts are separated by an empty line: an explanation, the columns, and the floors from the bottom up.
		String[] parts = read().split("\n\n");
		Map<Character, String[]> columns = new HashMap<>();
		for (String line : parts[1].split("\n")) columns.put(line.charAt(0), line.substring(2).split(" "));
		for (int floor = 0; floor < parts.length - 2; floor++) {
			String[] rows = parts[floor + 2].split("\n");
			for (int z = 0; z < rows.length - 1; z++) {
				String row = rows[z + 1];
				for (int x = 0; x < row.length(); x++) add(columns, row.charAt(x), floor, corner.offset(x, floor * FLOOR_HEIGHT, z));
			}
		}
	}

	private void add(Map<Character, String[]> columns, char c, int floor, Pos bottom) {
		boolean place = Character.isUpperCase(c);
		if (place && places.put("" + floor + c, bottom.up(1)) != null) throw new IllegalStateException("two places called " + floor + c);
		String[] column = columns.getOrDefault(c, place ? columns.get('.') : null);
		if (column == null) throw new IllegalStateException("the map uses '" + c + "' without saying what it is");
		for (int i = 0; i < FLOOR_HEIGHT; i++) blocks.add(new Block(bottom.up(i), column[i]));
	}

	List<Block> blocks() {
		return blocks;
	}

	/** Where the feet are when standing at a named place. */
	Pos place(String name) {
		Pos p = places.get(name);
		if (p == null) throw new IllegalArgumentException("no place called " + name);
		return p;
	}

	private static String read() {
		try (InputStream in = Maze.class.getResourceAsStream(FILE)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new AssertionError("cannot read " + FILE, e);
		}
	}
}
