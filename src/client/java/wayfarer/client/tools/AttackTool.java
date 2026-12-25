package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.attacking.Attacking;
import wayfarer.client.control.PlayerControl;
import wayfarer.core.attacking.HuntProgress;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code attack}: fight a kind of mob and answer when one is dead. */
public final class AttackTool {
	private AttackTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Attacking attacking = new Attacking(control);
		JsonObject props = new JsonObject();
		props.add("entity", Args.textSchema("kind of mob to attack, such as zombie or cow"));
		props.add("anyway", Args.flagSchema("true to fight even if that would likely kill you; leave it out at first"));
		registry.register("attack",
			"Kill a mob of a kind, to defend yourself or for food. You hit what is within 3 blocks with the best weapon that you carry and move by "
				+ "yourself: out of the way of blows and arrows, up to a mob or an archer that does not come, behind something when you cannot get to an archer, "
				+ "and away from a creeper while it swells. Each hit pushes a mob away, so a single one on open ground as a rule costs no health, even with a bare "
				+ "hand: do not run from it, but attack it as soon as it comes. Others that attack you meanwhile are fought, too. An animal that does not "
				+ "hit back you go after by yourself, on ways that goto takes, but without opening doors, up to " + HuntProgress.FARTHEST + " blocks from where you "
				+ "are now; when it gets farther away, the answer tells where it is. Grown ones come first, because young ones drop nothing. "
				+ "When the fight would likely kill you, nothing happens but an answer with about how much health it could cost, without "
				+ "fireballs; and when it gets that bad during the fight, you get away if you are faster, and the answer says where you are. A stairway, a small "
				+ "room or a place beside a drop is bad, because you cannot step back there and mobs cannot be pushed away. "
				+ "With a shield, which equip puts into your off hand, you raise it by yourself where moving is no better: it stops blows, arrows and explosions "
				+ "from the front, but not the axe of a vindicator or piglin brute. "
				+ "Never hits players, villagers, golems, or mobs that are tame, have a name or are on a lead. It leaves out animals that you find no way to, but "
				+ "any animal in a fence may belong to the player, so ask first. Zombified piglins, wolves and bees call the others of their kind. "
				+ "Answers when the mob is dead and nothing else is after you, with n= how many of the kind if more than one, pos= where the last one died, "
				+ "also= other kinds that you killed, with= the weapon, and your health, then the drops that lie there now, with pos= where, so go there to pick them "
				+ "up; or why it stopped, or when the player pauses you. "
				+ "When a mob attacks you during another tool or while you think, you fight back by yourself: that tool answers ERR ATTACKED, and so does every "
				+ "other action until get_status has told you in an event how it went.",
			ToolRegistry.Hints.USE, Args.schema(props, "anyway"), (args, cancelled) -> {
			String entity = Args.text(args, "entity");
			boolean anyway = Args.flag(args, "anyway");
			return ActionCall.run("attacking", cancelled, stop -> attacking.start(entity, anyway, stop));
		});
	}
}
