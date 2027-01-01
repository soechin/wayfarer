package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import wayfarer.client.attacking.Combat.Found;
import wayfarer.client.control.Action;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.road.Chase;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Health;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightProgress;
import wayfarer.core.attacking.HuntProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Attacking a kind of mob until one is dead and no other mob is after the player. They go after it. */
final class Fight implements Dropping {
	/**
	 * The hint when there is no way to any of them. Design choice: what is cut off is likely an animal in a fence, which may belong to the user, and the
	 * usual hint would lead the AI in to it. Cost: it also asks for one that only stands on a ledge.
	 */
	private static final String TO_OTHERS = "go to others, which get_surroundings lists also farther away, and call attack there; when there are none, ask"
		+ " the user first, because this one may be the user's in a fence; when the user agrees, open the fence gate with switch_block, go in with goto,"
		+ " then call attack again";
	/** The same for a monster, which belongs to nobody. */
	private static final String TO_OTHER_MONSTERS = "go to others, which find_mobs lists, and call attack there; when there are none, call goto to the place of this"
		+ " one, then call attack again";

	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final boolean anyway;
	private final Course course;
	private final Combat combat;
	private final Chase hunt;
	/** Where what the mobs have dropped can be, or null while the player fights. */
	private AABB area;

	/** @param anyway whether to attack also when that would likely kill the player */
	Fight(LocalPlayer player, EntityType<?> kind, boolean anyway) {
		this.player = player;
		this.kind = kind;
		this.anyway = anyway;
		course = new Course(player, null, !anyway);
		combat = new Combat(player, kind, List.of(), course);
		boolean friendly = kind.getCategory().isFriendly();
		hunt = new Chase(player, friendly ? null : course.hurdles(), true, friendly ? TO_OTHERS : TO_OTHER_MONSTERS, ErrorCode.NOT_KILLED, "attack");
	}

	/** The fight and what comes after it, see {@link ClosingDoors}. */
	Action with(Dropping.PickedUp then) {
		return new ClosingDoors(then.after(player, this), course.hurdles(), combat::isInPeace);
	}

	@Override
	public String doing() {
		return "attacking " + MobSight.id(kind);
	}

	@Override
	public Phrase title() {
		return HudText.ATTACKING.of(Names.of(combat.foe() == null ? kind : combat.foe().getType()));
	}

	@Override
	public boolean spares(ItemStack stack) {
		return combat.isWon();
	}

	@Override
	public boolean weighsShots() {
		return combat.weighsShots();
	}

	@Override
	public Phrase quickMove() {
		return combat.move();
	}

	@Override
	public Entity foe() {
		return combat.foe();
	}

	@Override
	public ClientInput input() {
		return hunt.input() == null ? combat.input() : hunt.input();
	}

	@Override
	public int maxTicks() {
		return FightProgress.MAX_TICKS;
	}

	@Override
	public AABB area() {
		return area;
	}

	/** It fights whatever else attacks the player. */
	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.ATTACKED;
	}

	/** Why the player cannot attack any of the kind now, or had better not, or null. */
	ToolResult refusal() {
		Found found = combat.look(hunt.cutOff());
		if (found.prey() != null && !MobFacts.hitsBack(found.prey())) return null;
		if (found.refused() != null) {
			// It may come down, and others of its kind with it.
			if (combat.canShoot()) return anyway ? null : tooDangerous(course.target(), true);
			if (combat.tooDangerous() != null) return combat.tooDangerous();
			if (found.prey() == null) return found.refused();
		}
		if (anyway) return null;
		return Nearby.of(Mob.class, player, HuntProgress.FARTHEST).stream().filter(mob -> mob.getType() == kind && MobFacts.spared(mob) == null)
			.min(Comparator.comparing(player::distanceToSqr)).filter(MobFacts::hitsBack).map(mob -> tooDangerous(mob, found.refused() == null)).orElse(null);
	}

	/** @param here whether the player fights it where they are now, and does not go to it first */
	private ToolResult tooDangerous(Mob mob, boolean here) {
		String weapon = Weapons.name(player.getInventory().getItem(Weapons.best(player, mob)));
		return FightOdds.refusal(MobSight.id(kind), weapon, MobFacts.foes(player, mob, here), Health.left(player));
	}

	@Override
	public ToolResult tick() {
		Found found = combat.look(hunt.cutOff());
		if (!found.more() && combat.place() != null) return won();
		if (!found.more() && combat.gotAway()) return gotAway();
		if (!found.more() && !found.isHunt() && found.refused() != null) {
			if (combat.blewUp()) return gone();
			return hunt.noWay() != null ? hunt.noWay() : found.refused();
		}
		// On the way to a calm one things may have changed, and it is the first hit that begins the fight.
		if (!anyway && !found.more() && found.mob() != null && MobFacts.hitsBack(found.mob())) {
			ToolResult refused = tooDangerous(found.mob(), true);
			if (refused != null) return refused;
		}
		FightProgress.State state = combat.tick(found);
		if (state != FightProgress.State.FIGHTING) return combat.place() != null ? won() : combat.gotAway() ? gotAway() : gaveUp(state);
		if (found.isHunt()) return hunt.tick(found.prey());
		hunt.rest();
		return null;
	}

	private ToolResult won() {
		long count = combat.killed().stream().filter(one -> one == kind).count();
		String others = combat.killed().stream().filter(one -> one != kind).map(MobSight::id).distinct().collect(Collectors.joining(","));
		area = player.getBoundingBox().inflate(Nearby.RADIUS);
		return ToolResult.ok(Kv.of("OK").put(count > 0 ? "killed" : "died", MobSight.id(kind)).put("n", count > 1 ? count : null)
			.put("pos", BlockSurroundings.text(combat.place())).put("also", others.isEmpty() ? null : others)
			.put("with", Weapons.name(player.getMainHandItem())).put("health", player.getHealth()));
	}

	private ToolResult gone() {
		return ToolResult.error(ErrorCode.NOT_KILLED, "the creeper has blown up", "call get_status to see how you are");
	}

	private ToolResult gotAway() {
		return ToolResult.error(ErrorCode.NOT_KILLED, "you have got away from the mobs, because they would have killed you; you are at "
			+ BlockSurroundings.text(player.blockPosition()) + " with health=" + player.getHealth(),
			"call eat until food is " + FoodConstants.HEAL_LEVEL + " or more, and go on with something else until health is " + Math.round(player.getMaxHealth())
				+ " again; then call attack again, and when you get away once more, make better weapons and armor first");
	}

	private ToolResult gaveUp(FightProgress.State state) {
		String name = MobSight.id(kind);
		return switch (state) {
			case FIGHTING -> throw new IllegalStateException("the fight goes on");
			case NONE_CAME -> ToolResult.error(ErrorCode.NOT_KILLED, "no " + name + " has come into reach",
				"go closer with goto, then call attack again; when that fails too, leave it and go on");
			case HURT_FROM_AFAR -> ToolResult.error(ErrorCode.NOT_KILLED, "you were hurt while no " + name + " was in reach",
				"go with goto to where blocks are between you and what shoots" + (Bow.isReady(player) ? "" : "; attack shoots back at what it finds no way to when you "
					+ "carry a bow and arrows"));
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_KILLED, Hand.busy(player) != null ? Hand.busy(player) : "something is in the way of " + doing());
			case NO_EFFECT -> ToolResult.error(ErrorCode.NOT_KILLED, "your hits do nothing to the " + name,
				"go away from it with goto; the server may not allow it here");
			case TOO_LONG -> ToolResult.error(ErrorCode.NOT_KILLED, "the " + name + " is still alive after a minute", "call attack again to go on");
		};
	}

	/** Cost: a click that was sent still counts. */
	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_KILLED);
	}
}
