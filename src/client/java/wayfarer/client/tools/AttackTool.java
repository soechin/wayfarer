package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.entity.player.Player;
import wayfarer.client.attacking.Attackers;
import wayfarer.client.attacking.Attacking;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.road.PickingUp;
import wayfarer.core.attacking.HuntProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.shooting.Aim;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code attack}: fight a kind of mob and answer when one is dead. */
public final class AttackTool {
	private static final int REACH = (int) Player.DEFAULT_ENTITY_INTERACTION_RANGE;

	private AttackTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control, Attackers attackers) {
		Attacking attacking = new Attacking(control, PickingUp::andStay, attackers);
		JsonObject props = new JsonObject();
		props.add("entity", Args.textSchema("kind of mob to fight, such as zombie, enderman or cow; or end_crystal"));
		props.add("anyway", Args.flagSchema("true to fight although that would likely kill you. Leave it out at first: such a fight is then refused, and the error says "
			+ "about how much health it could cost"));
		registry.register("attack",
			"Fights mobs of any kind until one of the kind is dead and nothing else is after you. Use it for any purpose, for example defense, food, "
				+ "or a drop that you need, such as ender_pearl from an enderman, string from a spider or feather from a chicken. It leaves out only "
				+ "players, villagers, wandering traders, golems, allays, and mobs that are tame, have a name or are on a lead. One "
				+ "call does the whole fight: it takes the best weapon that you carry, moves you, and fights whatever else attacks you. It fights by "
				+ "hand; a mob that hits back and to which there is no way, such as a ghast, it shoots from up to " + (int) Aim.FARTHEST + " blocks away when you carry a "
				+ "bow and arrows. For one more of the kind, call it again. A mob that hits back, such as a zombie, skeleton or creeper: it fights one that comes at you or "
				+ "shoots at you. It moves you up to an archer, and away from a creeper while it swells. When the mob is "
				+ "calm or has not seen you, and you cannot shoot it from where you are, the answer is CANNOT_REACH: go within " + REACH + " blocks of it with goto, then call "
				+ "attack again. When you attack one of a group, such as zombified_piglin, wolf or bee, the others near it attack you, too. A mob that does not hit "
				+ "back, such as a cow: it goes after one by itself where the way is open, when it is at most " + HuntProgress.FARTHEST + " blocks "
				+ "away from you. Go through a closed door with goto first. Young ones drop nothing, so it takes them last. Animals in a fence may belong "
				+ "to the user. It stays outside of a closed fence, but hits an animal in it that is within " + REACH + " blocks of you: stand "
				+ "farther away from the fence, and it goes to those outside. When the fight would likely kill you, the answer is NOT_ALLOWED with "
				+ "about how much health it could cost; fire and poison come on top. When it gets that bad during the fight, you get away if you are "
				+ "faster, and the answer says where you are. The reply: killed= the kind, or died= when something else killed it; n= how many of it "
				+ "if more than one; pos= where the last one died; also= other kinds that you killed; with= your weapon, none for a bare hand; "
				+ "health= what you have left. After the fight you pick up what dropped, as far as you can walk there and back, and stay there: you= is "
				+ "where you are now. got lists what you have picked up, or got none=true, and drops what is left, with pos= and others= where it lies "
				+ "and why= the reason. The ender_dragon takes several calls: it is hit by hand where it lands, and each call ends after at "
				+ "most " + WaitLimits.LONGEST_CALL / WaitLimits.SECOND + " seconds with NOT_KILLED and how much health it has left. As long as there are end_crystals, "
				+ "which heal it, the answer is NOT_ALLOWED. An end_crystal on its pillar it lets explode by hand: it gets you up beside it on blocks that you carry, such as "
				+ "end_stone or dirt, hides you behind one of them, hits the crystal, and brings you down again over the blocks, which it takes away. In that reply, left= is "
				+ "how many others you know of, and helper_blocks are those of the way up that are still there.",
			ToolRegistry.Hints.USE, Args.schema(props, "anyway"), (args, cancelled) -> {
			String entity = Args.text(args, "entity");
			boolean anyway = Args.flag(args, "anyway");
			return ActionCall.run("attacking", cancelled, stop -> attacking.start(entity, anyway, stop));
		});
	}
}
