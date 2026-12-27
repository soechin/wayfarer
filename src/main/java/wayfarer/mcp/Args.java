package wayfarer.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Reads tool arguments. A bad argument throws {@link Invalid}, which {@link ToolRegistry} turns into INVALID_ARGUMENT. */
public final class Args {
	/** An argument is missing or has the wrong type; the message says which, for the AI. */
	public static final class Invalid extends Exception {
		private static final long serialVersionUID = 1L;

		Invalid(String message) {
			super(message);
		}
	}

	private Args() {
	}

	/**
	 * Checks that a tool knows every argument by its name. One that is misspelled would count as left out otherwise, and leaving it out can mean more, such
	 * as all items instead of a few.
	 *
	 * @param schema what the tool takes, as from {@link #schema}
	 */
	static void checkNames(String tool, JsonObject args, JsonObject schema) throws Invalid {
		Set<String> known = schema.getAsJsonObject("properties").keySet();
		List<String> unknown = args.keySet().stream().filter(name -> !known.contains(name)).toList();
		if (unknown.isEmpty()) return;
		throw new Invalid(tool + " has no argument " + String.join(", ", unknown) + "; " + (known.isEmpty() ? "it takes none" : "it takes " + String.join(", ", known)));
	}

	/** The required whole-number argument {@code name}. */
	public static int integer(JsonObject args, String name) throws Invalid {
		Integer value = optionalInteger(args, name);
		if (value == null) throw new Invalid("missing " + name);
		return value;
	}

	/** The whole-number argument {@code name}, or null if it was left out. */
	public static Integer optionalInteger(JsonObject args, String name) throws Invalid {
		JsonElement e = args.get(name);
		if (e == null || e.isJsonNull()) return null;
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) throw new Invalid(name + " must be a whole number");
		try {
			return new BigDecimal(e.getAsString()).intValueExact();
		} catch (ArithmeticException | NumberFormatException ex) {
			throw new Invalid(name + " must be a whole number");
		}
	}

	/** The required text argument {@code name}. */
	public static String text(JsonObject args, String name) throws Invalid {
		String value = optionalText(args, name);
		if (value == null) throw new Invalid("missing " + name);
		return value;
	}

	/** The text argument {@code name}, or null if it was left out. */
	public static String optionalText(JsonObject args, String name) throws Invalid {
		JsonElement e = args.get(name);
		if (e == null || e.isJsonNull()) return null;
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString() || e.getAsString().isBlank()) {
			throw new Invalid(name + " must be a text that is not empty");
		}
		return e.getAsString().strip();
	}

	/** The texts in the argument {@code name}, separated by commas, each once; empty if it was left out. */
	public static List<String> optionalTexts(JsonObject args, String name) throws Invalid {
		String value = optionalText(args, name);
		if (value == null) return List.of();
		List<String> texts = Arrays.stream(value.split(",", -1)).map(String::strip).distinct().toList();
		if (texts.contains("")) throw new Invalid(name + " must have something before and after each comma");
		return texts;
	}

	/** The yes-or-no argument {@code name}, or false if it was left out. */
	public static boolean flag(JsonObject args, String name) throws Invalid {
		JsonElement e = args.get(name);
		if (e == null || e.isJsonNull()) return false;
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isBoolean()) throw new Invalid(name + " must be true or false");
		return e.getAsBoolean();
	}

	/** The schema of one whole-number argument, for {@link #schema}. */
	public static JsonObject integerSchema(String description) {
		return schema("integer", description);
	}

	/** The schema of one text argument, for {@link #schema}. */
	public static JsonObject textSchema(String description) {
		return schema("string", description);
	}

	/** The schema of one yes-or-no argument, for {@link #schema}. */
	public static JsonObject flagSchema(String description) {
		return schema("boolean", description);
	}

	private static JsonObject schema(String type, String description) {
		JsonObject o = new JsonObject();
		o.addProperty("type", type);
		o.addProperty("description", description);
		return o;
	}

	/** An object schema whose properties are all required except those named in {@code optional}; nothing else is allowed. */
	public static JsonObject schema(JsonObject properties, String... optional) {
		JsonObject o = new JsonObject();
		o.addProperty("type", "object");
		o.add("properties", properties);
		JsonArray required = new JsonArray();
		for (String key : properties.keySet()) {
			if (!List.of(optional).contains(key)) required.add(key);
		}
		o.add("required", required);
		o.addProperty("additionalProperties", false);
		return o;
	}
}
