package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.MobSight;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.PetOrder;

import java.util.List;
import java.util.concurrent.Future;

/** Tells the pets of the player to sit down or to get up. Client thread only. */
public final class Ordering {
	/** Vanilla: of the tame animals only these have a {@code SitWhenOrderedToGoal}. */
	private static final List<EntityType<?>> KINDS = List.of(EntityTypes.WOLF, EntityTypes.CAT, EntityTypes.PARROT);

	private final PlayerControl control;

	public Ordering(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can tell one where they stand, and starts it until {@code cancelled} is done.
	 *
	 * @param entity the kind of pet
	 * @param state  what it is to do, as the AI has written it
	 */
	public Started start(String entity, String state, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("tell a pet to sit down or to get up");
		if (unavailable != null) return Started.answered(unavailable);
		EntityType<?> kind = MobSight.kind(entity);
		ToolResult wrong = PetOrder.refusal(kind == null ? entity : MobSight.id(kind), state, KINDS.stream().map(MobSight::id).toList());
		if (wrong != null) return Started.answered(wrong);
		OrderingPet action = new OrderingPet(Minecraft.getInstance().player, kind, PetOrder.of(state));
		Started refused = action.refusal();
		return refused != null ? refused : control.start(Minecraft.getInstance().player, action, cancelled);
	}
}
