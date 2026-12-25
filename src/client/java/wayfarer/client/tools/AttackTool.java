package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.entity.player.Player;
import wayfarer.client.attacking.Attacking;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.HuntProgress;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code attack}: fight a kind of mob and answer when one is dead. */
public final class AttackTool {
	private static final int REACH = (int) Player.DEFAULT_ENTITY_INTERACTION_RANGE;

	private AttackTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Attacking attacking = new Attacking(control);
		JsonObject props = new JsonObject();
		props.add("entity", Args.textSchema("kind of mob to fight, such as zombie, enderman or cow"));
		props.add("anyway", Args.flagSchema("true to fight although that would likely kill you. Leave it out at first: such a fight is then refused, and the error says "
			+ "about how much health it could cost"));
		registry.register("attack",
			"Fights mobs of any kind until one of the kind is dead and nothing else is after you. Use it for any purpose, for example defense, food, or "
				+ "a drop that you need, such as ender_pearl from an enderman, string from a spider or feather from a chicken. It leaves out only players, "
				+ "villagers, wandering traders, golems, allays, the ender_dragon, and mobs that are tame, have a name or are on a lead. One call does the "
				+ "whole fight: it takes the best weapon that you carry, moves you, and fights whatever else attacks you. For one more of the kind, call it "
				+ "again. "
				+ "A mob that hits back, such as a zombie, skeleton or creeper: when it comes at you or shoots at you, call attack at once, even with a bare "
				+ "hand. It moves you up to an archer, and away from a creeper while it swells. On open ground, each hit pushes a single mob away before it "
				+ "reaches you. When the mob is calm or has not seen you, the answer is CANNOT_REACH: go within " + REACH + " blocks of it with goto, then "
				+ "call attack again. When you attack one of a group, such as zombified_piglin, wolf or bee, the others near it attack you, too. Open ground "
				+ "is the best place: on a stairway, in a small room or beside a drop you cannot step back and are hit more "
				+ "often. When you carry a shield, put it on with equip first: it stops blows, arrows and explosions from the front, except the axe of a "
				+ "vindicator or piglin_brute. "
				+ "A mob that does not hit back, such as a cow: it goes after one by itself where the way is open, up to " + HuntProgress.FARTHEST + " blocks "
				+ "from where you are now. Go through a closed door with goto first. Young ones drop nothing, so it takes them last. Animals in a fence may "
				+ "belong to the user: stand more than " + REACH + " blocks away from the fence, and it goes to those outside. When the answer is NO_PATH "
				+ "because all of them are in a fence, go to others farther away: get_surroundings lists animals up to " + Nearby.ANIMAL_RADIUS
				+ " blocks away. When there are no others, ask the user first. When the user agrees, open the fence gate with switch_block, go in with goto, "
				+ "close the gate, then call attack. "
				+ "When the fight would likely kill you, the answer is NOT_ALLOWED with about how much health it could cost; fire and poison come on top. "
				+ "When it gets that bad "
				+ "during the fight, you get away if you are faster, and the answer says where you are. "
				+ "The reply: killed= the kind, or died= when something else killed it; n= how many of it if more than one; pos= where the last one died; "
				+ "also= other kinds that you killed; with= your weapon, none for a bare hand; health= what you have left. Then drops lists what lies there "
				+ "now, with pos= and others= where: go there with goto to pick it up. "
				+ "When a mob attacks you during another tool or while you think, you fight back by yourself. That tool and every other action then answer "
				+ "ERR ATTACKED until get_status has told you how it went, so call get_status first.",
			ToolRegistry.Hints.USE, Args.schema(props, "anyway"), (args, cancelled) -> {
			String entity = Args.text(args, "entity");
			boolean anyway = Args.flag(args, "anyway");
			return ActionCall.run("attacking", cancelled, stop -> attacking.start(entity, anyway, stop));
		});
	}
}
