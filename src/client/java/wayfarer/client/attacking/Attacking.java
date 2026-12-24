package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Attacks mobs. Client thread only. */
public final class Attacking {
	private final PlayerControl control;

	public Attacking(PlayerControl control) {
		this.control = control;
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
		Identifier id = Identifier.tryParse(name);
		EntityType<?> kind = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
		if (kind == null) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no mob " + name,
				"write its id, such as zombie; get_surroundings lists the ids of what is around you"));
		}
		Fight fight = new Fight(player, kind, anyway);
		ToolResult refused = fight.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, fight, cancelled);
	}
}
