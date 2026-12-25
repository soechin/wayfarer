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
				+ "still be there. When get_status still lists your things, the world has let you keep them. Otherwise they lie at died_pos= in the dimension "
				+ "died_dim=. When dim= is another one, first go through a portal to died_dim= with enter_portal. Then go to died_pos= with goto or make_path "
				+ "to pick them up. They disappear after 5 minutes, which pass only while a player is near them. After died_of=lava or died_of=out_of_world, "
				+ "get new things instead: lava has burned them, or they have fallen out of the world, too.",
			ToolRegistry.Hints.MOVE, ToolRegistry.noArgs(), (_, cancelled) -> ActionCall.run("respawning", cancelled, respawning::start));
	}
}
