package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

/** What the player sits in, and what the AI is told where that keeps them from something. Client thread only. */
public final class Riding {
	private Riding() {
	}

	/** The boat that the player rows, or null when they sit in none or somebody else has the oars. */
	public static AbstractBoat boat(LocalPlayer player) {
		return player.getVehicle() instanceof AbstractBoat boat && boat.getControllingPassenger() == player ? boat : null;
	}

	/** What a player does who rides something. */
	public static String doing(LocalPlayer player) {
		return boat(player) == null ? "you are riding something" : "you sit in a boat";
	}

	/** The next step for them: out of a boat they get by themselves. */
	public static String hint(LocalPlayer player) {
		return boat(player) == null ? PlayerControl.ASK_USER : "call sail with x and z of a place on land, which takes you ashore, then call it again";
	}

	/** The hint how the player gets away from something: {@code goto} does not work for one who rides. */
	public static String away(LocalPlayer player) {
		if (!player.isPassenger()) return "go away from it with goto";
		return boat(player) == null ? "ask the user to get off, then go away from it with goto" : "go away from it with sail";
	}
}
