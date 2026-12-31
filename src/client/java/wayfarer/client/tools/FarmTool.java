package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.farming.Farming;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.farming.Crop;
import wayfarer.core.farming.FieldArea;
import wayfarer.core.farming.FieldRules;
import wayfarer.core.farming.Wish;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.RoadProgress;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code farm}: look after a field, and answer when all of it is done or a part of it. */
public final class FarmTool {
	private FarmTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Farming farming = new Farming(control);
		JsonObject props = new JsonObject();
		props.add("x1", Args.integerSchema("x of one corner of the field, such as 10; east is +x. The field is at most " + FieldArea.MAX_SIDE + " by " + FieldArea.MAX_SIDE));
		props.add("z1", Args.integerSchema("z of that corner, such as -8; south is +z, north is -z"));
		props.add("x2", Args.integerSchema("x of the opposite corner, such as 18. Both corners belong to the field: from 10 to 18 are 9 blocks"));
		props.add("z2", Args.integerSchema("z of the opposite corner, such as 0"));
		props.add("y", Args.integerSchema("y of the ground of the field, such as 63 for farmland there: one below the y of the crops"));
		props.add("plant", Args.textSchema("what to plant wherever the ground is empty or has only wild grass on it, one of these: " + Crop.SEEDS
			+ ". Left out: only where it harvests, the same again. " + Wish.NOTHING + ": nothing at all"));
		props.add("leave_ripe", Args.flagSchema("true to leave ripe crops where they are, and only till and plant. Give plant together with it"));
		registry.register("farm",
			"Looks after a whole field of wheat, carrots, potatoes, beetroots or nether wart in one call: harvests every crop that is ripe, plants the same again there, and "
				+ "picks up what drops. With plant it also makes a field or fills the gaps in one: wherever the ground is empty or has only wild grass on it, it breaks the grass, makes "
				+ "farmland of dirt and grass_block with a hoe that you carry, and plants that there; nether_wart goes on soul_sand, which is not tilled. Wild grass is "
				+ String.join(", ", FieldRules.WILD_GRASS) + "; it stays where nothing gets planted. It walks around by itself, over open ways, and works only inside "
				+ "the area, on one layer of ground: call it once for each layer of a field with steps. It uses what you carry and what it has just picked up. It leaves everything "
				+ "else as it is: crops that are not ripe, other plants such as flowers, saplings, melons, pumpkins, sugar cane and berries, blocks that stand on the ground, dirt paths, and "
				+ "ground that is too dark for a crop to grow. Closed doors and fence gates stay closed: for a field behind one, go inside first. The reply comes when "
				+ "it is done, or after about " + RoadProgress.MAX_TICKS / WaitLimits.SECOND / 60 + " minutes: harvested=, planted= and tilled= are how many blocks the server has "
				+ "confirmed, growing= is how many crops are not ripe yet, empty= how many blocks of farmland have nothing on them because plant was left out, and not_empty= on how many "
				+ "something else stands, which the lines under not_empty name. dry= is how many blocks of farmland have no water within 4 blocks to a side, at their height or one "
				+ "above: crops grow more slowly there, and without one it turns back into dirt. left= is what is still to be done, and the lines under left say where and why= it is "
				+ "left; call it again with the same arguments to go on. The lines under got say of what you carry more than before, those under drops what still lies there.",
			ToolRegistry.Hints.BREAK, Args.schema(props, "plant", "leave_ripe"), (args, cancelled) -> {
				int x1 = Args.integer(args, "x1");
				int z1 = Args.integer(args, "z1");
				int x2 = Args.integer(args, "x2");
				int z2 = Args.integer(args, "z2");
				int y = Args.integer(args, "y");
				String plant = Args.optionalText(args, "plant");
				boolean keepsRipe = Args.flag(args, "leave_ripe");
				ToolResult refused = FieldArea.refusal(x1, z1, x2, z2);
				if (refused == null) refused = Wish.refusal(plant, keepsRipe);
				if (refused != null) return refused;
				FieldArea area = FieldArea.of(x1, z1, x2, z2, y);
				Wish wish = Wish.of(plant, keepsRipe);
				return ActionCall.runOnceDown("farming", cancelled, stop -> farming.start(area, wish, stop));
			});
	}
}
