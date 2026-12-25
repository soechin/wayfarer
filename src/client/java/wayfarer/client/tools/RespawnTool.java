package wayfarer.client.tools;

import wayfarer.client.control.PlayerControl;
import wayfarer.client.respawning.Respawning;
import wayfarer.core.respawning.DeathNews;
import wayfarer.mcp.ToolRegistry;

/** {@code respawn}: bring the dead player back to life and answer when they can go on. */
public final class RespawnTool {
	private RespawnTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control, DeathNews deaths) {
		Respawning respawning = new Respawning(control, deaths);
		// Vanilla: a dropped item disappears after 6000 game ticks, 5 minutes (ItemEntity.LIFETIME). They only count while a player is
		// near enough for it to move (ServerLevel.tick).
		registry.register("respawn",
			"Brings you back to life after you died. Call it when an error says DEAD, or get_status says health=0. You come back at the bed that you "
				+ "last used with sleep, or at the spawn point of the world. The reply: dim= and pos= where you are now, died_dim= and died_pos= where you "
				+ "died, died_of= what killed you, such as fall, mob or lava, and killer= the kind of mob that did it or that you were fighting, which may "
				+ "still be there. What you carried lies where you died: go there with goto or make_path to get it back. It disappears after 5 minutes, which "
				+ "pass only while a player is near it. After died_of=lava, get new things instead, because lava burns what falls into it. When get_status "
				+ "still lists your things, the world has let you keep them.",
			ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), (_, cancelled) -> ActionCall.run("respawning", cancelled, respawning::start));
	}
}
