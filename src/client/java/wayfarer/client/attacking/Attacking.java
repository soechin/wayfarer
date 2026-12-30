package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.MobSight;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Attacks mobs. Client thread only. */
public final class Attacking {
	private final PlayerControl control;
	private final Dropping.PickedUp then;
	private final Attackers attackers;
	/** The blocks that the player has put under their feet beside an end crystal and that are still there, the highest last. */
	private List<Pos> steps = List.of();

	/**
	 * @param then      how the player gets what the mobs drop
	 * @param attackers which other mobs attack them meanwhile
	 */
	public Attacking(PlayerControl control, Dropping.PickedUp then, Attackers attackers) {
		this.control = control;
		this.then = then;
		this.attackers = attackers;
	}

	/**
	 * Checks whether a mob of the kind can be attacked, and starts it until {@code cancelled} is done.
	 *
	 * @param name   id of the kind of mob
	 * @param anyway whether to attack also when the fight would likely kill the player
	 */
	public Started start(String name, boolean anyway, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("attack");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		if (Identifier.tryParse(name) instanceof Identifier id && id.equals(EntityType.getKey(EntityTypes.END_CRYSTAL))) return atCrystal(player, anyway, cancelled);
		EntityType<?> kind = MobSight.kind(name);
		if (kind == null) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no mob " + name,
				"write its id, such as zombie; get_surroundings lists the ids of what is around you"));
		}
		if (kind == EntityTypes.ENDER_DRAGON) {
			return control.start(player, DragonFight.of(player, anyway, attackers), cancelled);
		}
		Fight fight = new Fight(player, kind, anyway);
		ToolResult refused = fight.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, then.after(player, fight), cancelled);
	}

	private Started atCrystal(LocalPlayer player, boolean anyway, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("place");
		return unavailable != null ? Started.answered(unavailable) : control.start(player, CrystalClimb.of(player, anyway, steps, left -> steps = left), cancelled);
	}
}
