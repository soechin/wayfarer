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
			"Come back to life after you died, which an error DEAD or health=0 in get_status tells. You come back at the bed you "
				+ "last used with sleep, or at the spawn point of the world. What you carried fell where you died, and disappears after 5 minutes, "
				+ "which only pass while a player is near it, unless the world lets you keep it. Not possible in a hardcore world. "
				+ "Answers when you can go on, with dim= and pos= where you are, died_dim= and died_pos= where you died, "
				+ "died_of= what killed you, such as fall, mob, or lava, which also burns what falls into it, and killer= the kind of mob that did it or "
				+ "that you were fighting, if there was one.",
			ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), (_, cancelled) -> ActionCall.run("respawning", cancelled, respawning::start));
	}
}
