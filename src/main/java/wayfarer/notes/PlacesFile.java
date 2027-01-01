package wayfarer.notes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaReader;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.places.Contents;
import wayfarer.core.places.UsedPlace;
import wayfarer.core.places.UsedPlaces;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The file with the places that the player has used in one world: a JSON object with a list of them, each with only what there is to say of it. */
final class PlacesFile extends WorldFile<UsedPlaces> {
	/**
	 * Derived: a large chest has 54 slots, and a line with an item takes less than 100 bytes when its id has at most 80 letters, so a place takes less than 6 KiB.
	 * For {@link UsedPlaces#MAX} of them that is less than 3 MiB. Cost: a world with longer ids in hundreds of full chests gets a file that counts as damaged.
	 */
	private static final int MAX_BYTES = 4 << 20;
	private static final String PLACES = "places";
	private static final Pattern POS = Pattern.compile("(-?\\d{1,8}),(-?\\d{1,8}),(-?\\d{1,8})");

	PlacesFile(WorldFolder world) {
		super(world, PLACES, MAX_BYTES, UsedPlaces.NONE);
	}

	/** Holds what is read to the same rules as what the game tells, because anybody can change the file, or give away a world with one. */
	@Override
	UsedPlaces parse(JsonReader in) throws IOException, Damaged {
		List<UsedPlace> places = new ArrayList<>();
		try {
			if (!in.hasNext() || !in.nextName().equals(PLACES)) throw new Damaged("it has no places");
			in.beginArray();
			while (in.hasNext()) places.add(place(in));
			in.endArray();
			if (in.hasNext()) throw new Damaged("it has something other than places");
		} catch (IllegalStateException | NumberFormatException _) {
			throw new Damaged("it has a value of another kind");
		}
		return new UsedPlaces(places);
	}

	private static UsedPlace place(JsonReader in) throws IOException, Damaged {
		String block = null;
		String dimension = null;
		Pos pos = null;
		Pos otherHalf = null;
		boolean spawn = false;
		String leadsTo = null;
		Pos cameOut = null;
		Integer free = null;
		SequencedMap<String, Integer> items = new LinkedHashMap<>();
		long used = 0;
		in.beginObject();
		while (in.hasNext()) {
			switch (in.nextName()) {
				case "block" -> block = id(in);
				case "dimension" -> dimension = id(in);
				case "pos" -> pos = pos(in);
				case "other_half" -> otherHalf = pos(in);
				case "spawn" -> spawn = in.nextBoolean();
				case "leads_to" -> leadsTo = id(in);
				case "came_out" -> cameOut = pos(in);
				case "free" -> free = in.nextInt();
				case "items" -> items = items(in);
				case "used" -> used = in.nextLong();
				default -> throw new Damaged("it has a place with something that no place has");
			}
		}
		in.endObject();
		if (block == null || dimension == null) throw new Damaged("it has a place without block or dimension");
		if ((leadsTo == null) != (cameOut == null)) throw new Damaged("it has a portal with only one of leads_to and came_out");
		return new UsedPlace(block, dimension, pos, otherHalf, spawn, leadsTo == null ? null : new BlockPlace(leadsTo, cameOut.x(), cameOut.y(), cameOut.z()),
			free == null ? null : new Contents(free, items), used);
	}

	private static String id(JsonReader in) throws IOException, Damaged {
		if (in.peek() != JsonToken.STRING) throw new Damaged("it has a value of another kind");
		String id = in.nextString();
		if (!AreaReader.isId(id)) throw new Damaged("it has an id that is not written like one");
		return id;
	}

	private static Pos pos(JsonReader in) throws IOException, Damaged {
		Matcher pos = POS.matcher(in.nextString());
		if (!pos.matches()) throw new Damaged("it has a position that is not written like one");
		return new Pos(Integer.parseInt(pos.group(1)), Integer.parseInt(pos.group(2)), Integer.parseInt(pos.group(3)));
	}

	private static SequencedMap<String, Integer> items(JsonReader in) throws IOException, Damaged {
		SequencedMap<String, Integer> items = new LinkedHashMap<>();
		in.beginObject();
		while (in.hasNext()) {
			String item = in.nextName();
			int count = in.nextInt();
			if (!AreaReader.isId(item) || count < 1) throw new Damaged("it has a wrong number of items");
			items.put(item, count);
		}
		in.endObject();
		return items;
	}

	@Override
	Object json(UsedPlaces places) {
		JsonArray list = new JsonArray();
		places.places().forEach(place -> list.add(json(place)));
		JsonObject json = new JsonObject();
		json.add(PLACES, list);
		return json;
	}

	private static JsonObject json(UsedPlace place) {
		JsonObject json = new JsonObject();
		json.addProperty("block", place.block());
		json.addProperty("dimension", place.dimension());
		if (place.pos() != null) json.addProperty("pos", text(place.pos()));
		if (place.otherHalf() != null) json.addProperty("other_half", text(place.otherHalf()));
		if (place.spawn()) json.addProperty("spawn", true);
		BlockPlace cameOut = place.cameOut();
		if (cameOut != null) {
			json.addProperty("leads_to", cameOut.dimension());
			json.addProperty("came_out", text(new Pos(cameOut.x(), cameOut.y(), cameOut.z())));
		}
		if (place.contents() != null) {
			json.addProperty("free", place.contents().free());
			JsonObject items = new JsonObject();
			place.contents().items().forEach(items::addProperty);
			json.add("items", items);
		}
		json.addProperty("used", place.used());
		return json;
	}

	private static String text(Pos pos) {
		return pos.x() + "," + pos.y() + "," + pos.z();
	}
}
