package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.core.observe.Box;
import wayfarer.mcp.Args;

/** The two corners of a box to look into, as arguments of a tool. */
final class AreaArgs {
	private AreaArgs() {
	}

	static JsonObject schema() {
		JsonObject props = new JsonObject();
		props.add("x1", Args.integerSchema("x of one corner, such as 10; east is +x"));
		props.add("y1", Args.integerSchema("y of that corner, such as 63; your feet are at the y of pos in get_status, and the block you stand on is one below, "
			+ "or at that y if it is a partial one such as a slab or farmland; crops are one above their farmland"));
		props.add("z1", Args.integerSchema("z of that corner, such as -8; south is +z, north is -z"));
		props.add("x2", Args.integerSchema("x of the opposite corner, such as 19"));
		props.add("y2", Args.integerSchema("y of the opposite corner, such as 68"));
		props.add("z2", Args.integerSchema("z of the opposite corner, such as 1"));
		return Args.schema(props);
	}

	static Box read(JsonObject args) throws Args.Invalid {
		return Box.between(Args.integer(args, "x1"), Args.integer(args, "y1"), Args.integer(args, "z1"),
			Args.integer(args, "x2"), Args.integer(args, "y2"), Args.integer(args, "z2"));
	}
}
