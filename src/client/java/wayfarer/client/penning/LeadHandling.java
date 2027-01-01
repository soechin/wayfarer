package wayfarer.client.penning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.EntityClick;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.road.Chase;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

/**
 * Goes up to an animal and puts it on the lead, or takes it off, with one click. Vanilla: the same click does both, so another one while the server has not
 * answered would undo the first ({@code Entity.interact}), and only the holder of the lead that the server tells of shows what came of it.
 */
final class LeadHandling implements Dropping {
	private static final String BESIDE_IT = "go beside it with goto, then call pen_animal again";

	private final LocalPlayer player;
	private final Mob animal;
	private final boolean on;
	private final Chase chase;
	private final ClientInput rest = new RestInput();
	private boolean pressed;
	private int waited;
	private int blocked;
	/** For how many ticks the player has waited for the animal to come. */
	private int stood;

	/** @param on whether it is to be on the lead, rather than off it */
	LeadHandling(LocalPlayer player, Mob animal, boolean on) {
		this.player = player;
		this.animal = animal;
		this.on = on;
		// Not at a sprint: that makes an armadillo roll up (vanilla Armadillo.isScaredBy).
		chase = new Chase(player, null, false, BESIDE_IT, ErrorCode.NOT_PENNED, "pen_animal");
	}

	@Override
	public String doing() {
		return on ? "putting it on the lead" : "taking it off the lead";
	}

	@Override
	public Phrase title() {
		return HudText.PENNING.of(Names.of(animal.getType()));
	}

	@Override
	public ClientInput input() {
		return chase.input() == null ? rest : chase.input();
	}

	@Override
	public int maxTicks() {
		return WaitLimits.LONGEST_CALL;
	}

	@Override
	public AABB area() {
		return on ? null : ItemsAround.area(animal.getBoundingBox());
	}

	@Override
	public ToolResult tick() {
		if (!animal.isAlive()) return ToolResult.error(ErrorCode.NOT_PENNED, "it is dead");
		if ((animal.getLeashHolder() == player) == on) return ToolResult.ok("OK");
		if (pressed && ((UseKey) Minecraft.getInstance()).wayfarer$used()) return ++waited <= WaitLimits.UNCONFIRMED ? null
			: ToolResult.error(ErrorCode.NOT_PENNED, "the server did not confirm " + doing() + "; it may not allow it here");
		pressed = false;
		if (chase.noWay() != null) return chase.noWay();
		Vec3 aim = MobSight.of(player, animal).aim();
		// One on the lead comes by itself.
		if (aim == null && !on && ++stood <= WaitLimits.BLOCKED) return null;
		if (aim == null) return chase.tick(animal);
		chase.rest();
		if (Hand.hold(player, on ? Carried.slot(player, stack -> stack.is(Items.LEAD)) : EntityClick.harmless(player))) {
			player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
			((UseKey) Minecraft.getInstance()).wayfarer$use(animal);
			pressed = true;
		}
		if (++blocked <= WaitLimits.BLOCKED) return null;
		return ToolResult.error(ErrorCode.NOT_PENNED, Hand.busyWithIt(player) != null ? Hand.busyWithIt(player) : "something is in the way of " + doing());
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_PENNED);
	}
}
