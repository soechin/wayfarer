package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.picturing.Photographer;
import wayfarer.core.nav.Pos;
import wayfarer.core.picturing.PictureTarget;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code take_picture}: what the world looks like from the eyes of the player, or from above them. */
public final class TakePictureTool {
	private TakePictureTool() {
	}

	public static void register(ToolRegistry registry) {
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("x of the block in the middle of the picture, such as 10; east is +x"));
		props.add("y", Args.integerSchema("y of that block, such as 66"));
		props.add("z", Args.integerSchema("z of that block, such as -8; south is +z, north is -z"));
		props.add("up", Args.integerSchema("for a picture from above: how many blocks the camera is above your eyes, such as 20, at most " + PictureTarget.MAX_UP
			+ "; 0 when left out"));
		registry.register("take_picture",
			"Takes a picture of the world and shows it to you. It shows how anything looks, such as a house, a landscape or a mob. x, y and z are the block "
				+ "in its middle, near or far. The picture is from your eyes, so what is between you and that block hides it: to see it from another side, go "
				+ "there with goto first. With up, the camera is so many blocks straight above your eyes instead, also above a roof, while you stay where "
				+ "you are: from there it shows a whole house or a village, and you in it. The picture is as dark as the world is, such as at night or in a "
				+ "cave without light. To learn which block is at which position, call inspect_area. In the reply, pos= is where you stand, camera= where the "
				+ "camera was when it was above you, dir= the compass direction in which it looked, and dist= how many blocks away the block in the middle "
				+ "is. When the camera looks down, the top of the picture is toward dir=. time= and weather= are as in get_surroundings.",
			ToolRegistry.Hints.READ, Args.schema(props, "up"), (args, cancelled) -> {
				PictureTarget target = PictureTarget.of(new Pos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z")), Args.optionalInteger(args, "up"));
				ToolResult refused = target.refusal();
				return refused != null ? refused : Photographer.take(target, cancelled);
			});
	}
}
