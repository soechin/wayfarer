package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Which of several mobs the player clicks on with an item.
 *
 * @param mob     null when refused
 * @param aim     where to look for the click
 * @param refused the reply when there is none to click on, otherwise null
 * @param tooFar  those to go closer to, when that is all that keeps the player from it; otherwise empty
 */
record Picked<M extends LivingEntity>(M mob, Vec3 aim, ToolResult refused, List<M> tooFar) {
	/**
	 * The best one as they stand now.
	 *
	 * @param kind  what they are
	 * @param mobs  all that are around
	 * @param unfit why the item does nothing to this one now, or null
	 */
	static <M extends LivingEntity> Picked<M> of(LocalPlayer player, Item item, EntityType<?> kind, List<M> mobs, Function<M, Unfit> unfit) {
		List<MobSight> sights = mobs.stream().map(mob -> MobSight.of(player, mob)).toList();
		List<AnimalRules.Candidate> candidates = new ArrayList<>();
		for (int i = 0; i < mobs.size(); i++) {
			M mob = mobs.get(i);
			candidates.add(new AnimalRules.Candidate(sights.get(i).seen(mob), mob.isBaby(), unfit.apply(mob)));
		}
		AnimalRules.Choice choice = AnimalRules.choose(Carried.id(item), MobSight.id(kind), candidates, player.entityInteractionRange());
		return choice.refused() != null ? new Picked<>(null, null, choice.refused(), choice.tooFar().stream().map(mobs::get).toList())
			: new Picked<>(mobs.get(choice.animal()), sights.get(choice.animal()).aim(), null, List.of());
	}

	/**
	 * The answer when there is none to click on, or null.
	 *
	 * @param again picks one of these as they stand when it is asked
	 */
	Started refusal(Function<List<M>, Picked<M>> again) {
		return Started.refused(hindrance(), () -> again.apply(tooFar).hindrance());
	}

	private Hindrance hindrance() {
		return refused == null ? null : new Hindrance(refused, tooFar.stream().map(LivingEntity::blockPosition).toList());
	}
}
