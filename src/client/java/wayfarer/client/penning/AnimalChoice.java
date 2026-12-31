package wayfarer.client.penning;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.Pen;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.SeenMob;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.LeadRules;
import wayfarer.core.penning.LeadRules.Candidate;
import wayfarer.core.penning.LeadRules.Held;
import wayfarer.core.penning.LeadRules.Unfit;
import wayfarer.core.result.ToolResult;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which animal of a kind the player brings into a pen. Client thread only. */
final class AnimalChoice {
	/**
	 * An animal, or why there is none.
	 *
	 * @param animal  null when refused
	 * @param refused the reply then, otherwise null
	 */
	record Chosen(Mob animal, ToolResult refused) {
	}

	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final Enclosure pen;
	/** Those that the player has not got to in this call. */
	private final Set<Mob> left = new HashSet<>();

	AnimalChoice(LocalPlayer player, EntityType<?> kind, Enclosure pen) {
		this.player = player;
		this.kind = kind;
		this.pen = pen;
	}

	/** The one of any kind that the player holds the lead of already, or null; refused when this call cannot go on with it. */
	Chosen held() {
		List<Mob> held = Nearby.of(Mob.class, player).stream().filter(mob -> mob.getLeashHolder() == player).toList();
		ToolResult refused = LeadRules.refusal(MobSight.id(kind), held.stream()
			.map(mob -> new Held(MobSight.id(mob.getType()), mob.getType().getWidth(), BlockSurroundings.text(mob.blockPosition()))).toList());
		return held.isEmpty() ? null : new Chosen(held.getFirst(), refused);
	}

	/** Does not take this one again. */
	void leave(Mob animal) {
		left.add(animal);
	}

	/** The nearest one that nothing speaks against. */
	Chosen next() {
		List<Mob> all = Nearby.of(Mob.class, player).stream().filter(mob -> mob.getType() == kind).toList();
		Grid grid = Walking.around(player).notOntoFences().remembered();
		LeadRules.Choice choice = LeadRules.choose(MobSight.id(kind), all.stream().map(mob -> candidate(grid, mob)).toList());
		return choice.refused() != null ? new Chosen(null, choice.refused()) : new Chosen(all.get(choice.animal()), null);
	}

	private Candidate candidate(Grid grid, Mob mob) {
		SeenMob seen = MobSight.of(player, mob).seen(mob);
		return new Candidate(seen, unfit(grid, mob, seen.distance() <= LeadRules.FARTHEST));
	}

	/** @param near whether it is near enough to look for a way, which takes the longest */
	private Unfit unfit(Grid grid, Mob mob, boolean near) {
		if (mob.isLeashed()) return Unfit.ON_A_LEAD;
		if (!mob.canBeLeashed()) return Unfit.NEVER;
		if (Nearby.isTame(mob)) return Unfit.TAME;
		if (mob.isBaby()) return Unfit.YOUNG;
		if (pen.holds(PenWorld.footprint(mob))) return Unfit.IN_THE_PEN;
		Pos place = Walking.place(player, grid);
		return left.contains(mob) || near && Pen.shutsIn(grid, BlockSurroundings.pos(mob.blockPosition()), place) ? Unfit.CUT_OFF : null;
	}
}
