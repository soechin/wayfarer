package wayfarer.notes;

import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import wayfarer.core.building.Blueprint;
import wayfarer.core.building.Unfinished;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The file with the unfinished building of one world: a JSON object with its dimension, its blocks as in a call of {@code build}, what is left, and
 * the helper blocks that are still there, written like the blocks. There are none in a file without them.
 */
final class BuildingFile extends WorldFile<Unfinished> {
	/**
	 * Derived: a design comes in a request of at most 1 MiB ({@code McpServer.MAX_BODY}), or out of a file that is no larger ({@link DesignFolder#MAX_BYTES}).
	 * The first is written almost as it came. When the other is moved, each number can get 8 characters longer, which is 24 for each of the at most 32,768
	 * places ({@link AreaReader#MAX_PLACES}), 0.75 MiB. What is left of a kind takes less than 100 bytes, as its id does.
	 */
	private static final int MAX_BYTES = 2 << 20;

	BuildingFile(WorldFolder world) {
		super(world, "building", MAX_BYTES, null);
	}

	/** Holds what is read to the same rules as what {@code build} takes, because anybody can change the file, or give away a world with one. */
	@Override
	Unfinished parse(JsonReader in) throws IOException, Damaged {
		String dimension = null;
		String blocks = null;
		Map<String, Integer> left = null;
		String helpers = null;
		try {
			while (in.hasNext()) {
				String name = in.nextName();
				if (name.equals("dimension") && dimension == null) dimension = in.nextString();
				else if (name.equals("blocks") && blocks == null) blocks = in.nextString();
				else if (name.equals("left") && left == null) left = left(in);
				else if (name.equals("helpers") && helpers == null) helpers = in.nextString();
				else throw new Damaged("it has something other than one building");
			}
		} catch (IllegalStateException | NumberFormatException _) {
			throw new Damaged("it has a value of another kind");
		}
		if (dimension == null || blocks == null || left == null) throw new Damaged("it is without dimension, blocks or left");
		if (!AreaReader.isId(dimension)) throw new Damaged("its dimension is not written like an id");
		return new Unfinished(dimension, design("blocks", blocks), left, helpers == null ? Map.of() : helpers(helpers));
	}

	private static Blueprint design(String name, String blocks) throws Damaged {
		Blueprint design = Blueprint.read(blocks).design();
		if (design == null) throw new Damaged("its " + name + " are not written as build takes blocks");
		return design;
	}

	private static Map<Pos, String> helpers(String helpers) throws Damaged {
		Map<Pos, String> ids = new LinkedHashMap<>();
		design("helpers", helpers).blocks().forEach((place, block) -> ids.put(place, block.id()));
		return ids;
	}

	private static Map<String, Integer> left(JsonReader in) throws IOException, Damaged {
		Map<String, Integer> left = new LinkedHashMap<>();
		in.beginObject();
		while (in.hasNext()) {
			String item = in.nextName();
			int count = in.nextInt();
			if (!AreaReader.isId(item) || count < 1 || left.put(item, count) != null) throw new Damaged("it has a wrong number of blocks in left");
		}
		in.endObject();
		return left;
	}

	@Override
	Object json(Unfinished building) {
		JsonObject json = new JsonObject();
		json.addProperty("dimension", building.dimension());
		json.addProperty("blocks", String.join("\n", building.design().lines()));
		JsonObject left = new JsonObject();
		building.left().forEach(left::addProperty);
		json.add("left", left);
		if (building.helpers().isEmpty()) return json;
		json.addProperty("helpers", building.helpers().entrySet().stream()
			.map(helper -> helper.getValue() + " at=" + helper.getKey().x() + "," + helper.getKey().y() + "," + helper.getKey().z()).collect(Collectors.joining("\n")));
		return json;
	}
}
