package wayfarer.client.penning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.core.hud.HudText;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Gate;
import wayfarer.core.penning.PenRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Future;

/** Brings animals into pens, one {@link Bringing} at a time. Client thread only. */
public final class Penning {
	private final PlayerControl control;
	private final Dropping.PickedUp then;

	/** @param then how the player gets the lead back that they take off an animal */
	public Penning(PlayerControl control, Dropping.PickedUp then) {
		this.control = control;
		this.then = then;
	}

	/**
	 * Checks whether there is a pen and an animal for it, and brings that in until {@code cancelled} is done. For a player in the air it starts a
	 * {@link Landing} instead, because the way begins where they come down.
	 *
	 * @param name id of the kind of animal
	 * @param at   a place inside of the pen
	 */
	public Started start(String name, BlockPos at, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("lead animals");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		EntityType<?> kind = MobSight.kind(name);
		if (kind == null) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no animal " + name,
				"write its id, such as cow; get_surroundings lists the ids of what is around you"));
		}
		ToolResult tooWide = PenRules.tooWide(MobSight.id(kind), kind.getWidth());
		if (tooWide != null) return Started.answered(tooWide);
		ToolResult unable = Walking.unable(player);
		if (unable != null) return Started.answered(unable);
		if (Landing.isNeeded(player)) {
			return control.start(player, Landing.ready(player, "bringing " + MobSight.id(kind) + " into a pen", HudText.PENNING.of(Names.of(kind))), cancelled);
		}
		Enclosure.Look look = PenWorld.look(player, at);
		return look.pen() == null ? Started.answered(look.none()) : control.start(player, ready(player, kind, look.pen()), cancelled);
	}

	private Ready ready(LocalPlayer player, EntityType<?> kind, Enclosure pen) {
		AnimalChoice choice = new AnimalChoice(player, kind, pen);
		AnimalChoice.Chosen chosen = choice.held();
		boolean held = chosen != null;
		List<Gate> open = pen.gates().stream().filter(gate -> PenWorld.isOpen(player.level(), gate)).toList();
		// Whatever comes of the animal, the player first gets out of the pen when they are shut in with it, and closes the gate when a call has left it open.
		boolean inside = pen.holds(PenWorld.footprint(player));
		if (chosen == null && !inside && open.isEmpty()) {
			chosen = choice.next();
			if (chosen.refused() == null && withoutLead(player) != null) return Ready.answered(withoutLead(player));
		}
		if (chosen != null && chosen.refused() != null) return Ready.answered(chosen.refused());
		if (open.size() > 1) return Ready.answered(PenRules.severalOpen(open));
		ToolResult none = null;
		Comparator<Gate> nearest = Comparator.comparingDouble(gate -> BlockSurroundings.at(gate.pos()).distToCenterSqr(player.position()));
		for (Gate gate : open.isEmpty() ? pen.gates().stream().sorted(nearest).toList() : open) {
			Grid grid = Walking.around(player);
			Pos waits = pen.waitingPlace(gate, grid);
			ToolResult refused = waits == null ? PenRules.tooSmall(gate) : noWay(player, grid, Goal.at(inside ? gate.inside() : gate.outside()), chosen != null, held);
			if (refused == null) return Ready.to(new Bringing(player, kind, chosen == null ? null : chosen.animal(), pen, gate, waits, choice, then));
			if (none == null) none = refused;
		}
		return Ready.answered(none);
	}

	/**
	 * Why the player does not get to the gate, or null. Without an animal to lead there, they only go up to an open gate to close it, and {@code goto} gets them
	 * nearer first when that is too far away for one walk.
	 *
	 * @param leads whether they go there with an animal
	 * @param held  whether they have it on the lead already
	 */
	private static ToolResult noWay(LocalPlayer player, Grid grid, Goal gate, boolean leads, boolean held) {
		return leads ? Stage.toward(player, grid, gate, held ? Leading.CLEAR_THE_WAY : Leading.WITH_GOTO).none()
			: Walking.to(player, grid, gate, Leading.WITH_GOTO).answer();
	}

	/** Why the player cannot put any animal on a lead, or null. */
	static ToolResult withoutLead(LocalPlayer player) {
		return Carried.slot(player, stack -> stack.is(Items.LEAD)) >= 0 ? null : PenRules.withoutLead(Leads.nearest(player));
	}
}
