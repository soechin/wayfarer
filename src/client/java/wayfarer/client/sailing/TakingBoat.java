package wayfarer.client.sailing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemFlight;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.core.breaking.Drops;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Keys;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sailing.SwimOut;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Breaks a boat, and swims to the item that floats away then, until the player picks it up. Where they cannot hit the boat, they first go to it. They hit it in every
 * tick with what they have in hand, as somebody does who clicks as fast as they can. Vanilla: a boat breaks when it has taken more than 40 damage, and a hit does 10 times that of the weapon. It loses 1 in each
 * tick ({@code VehicleEntity.hurtServer}, {@code AbstractBoat.tick}), so with a hit only every time that the weapon is ready again a hoe would never break it. A hit
 * that is not ready at all still does a fifth ({@code Player.baseDamageScaleFactor}), 2 with the bare hand. A spear hits only when it is ready ({@code
 * Player.cannotAttackWithItem}), so they take something else in hand, or nothing. Measured: with one of wood, stone, copper or gold the boat did not break in 5 seconds.
 * Client thread only.
 */
final class TakingBoat implements Dropping {
	/** Derived: with the bare hand it takes less than 40 ticks. The rest is for the way to it, for a mob in between, and for a server that answers late. */
	private static final int BREAKING = WaitLimits.UNCONFIRMED;
	/** Vanilla: how many ticks nobody picks up what has just dropped ({@code ItemEntity.setDefaultPickUpDelay}). */
	private static final int DELAY = 10;

	private final LocalPlayer player;
	private final AbstractBoat boat;
	private final Item item;
	private final int water;
	private final WalkInput input = new WalkInput();
	/** Where it was when it was there last. */
	private AABB place;
	/** The items of its kind that lay there before, by their numbers. */
	private Set<Integer> others = Set.of();
	private int ticks;
	/** For how many ticks it has been gone. */
	private int gone;

	TakingBoat(LocalPlayer player, AbstractBoat boat) {
		this.player = player;
		this.boat = boat;
		item = boat.getPickResult().getItem();
		water = Boats.height(boat);
		place = boat.getBoundingBox();
	}

	@Override
	public String doing() {
		return "taking the " + Boats.name(boat) + " along";
	}

	@Override
	public Phrase title() {
		return HudText.BREAKING.of(Names.of(boat.getType()));
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return BREAKING + SwimOut.MAX_TICKS;
	}

	/** Vanilla: what a player in creative mode breaks drops nothing. */
	@Override
	public AABB area() {
		return player.hasInfiniteMaterials() ? null : ItemsAround.area(place);
	}

	@Override
	public ToolResult tick() {
		if (boat.isRemoved()) return fetch();
		if (++ticks >= BREAKING) return ToolResult.error(ErrorCode.STUCK, "it did not break");
		place = boat.getBoundingBox();
		others = items().map(ItemEntity::getId).collect(Collectors.toSet());
		Vec3 aim = MobSight.of(player, boat).aim();
		if (aim == null) {
			// Something on the shore is in front of it, such as sugar cane, or it has floated away.
			swimTo(boat.position());
			return null;
		}
		input.set(Keys.NONE, false, false);
		int slot = Carried.slot(player, stack -> !stack.has(DataComponents.PIERCING_WEAPON));
		if (slot < 0 || !Hand.hold(player, slot)) return null;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
		((AttackKey) Minecraft.getInstance()).wayfarer$attack(boat);
		return null;
	}

	/**
	 * Swims to what it has dropped as long as that is in the water, and begins before it can be picked up. In deep water it sinks out of reach soon after that. On
	 * land that is up to whoever picks it up.
	 */
	private ToolResult fetch() {
		input.set(Keys.NONE, false, false);
		ItemEntity item = drop().orElse(null);
		if (area() == null || ++gone >= SwimOut.MAX_TICKS || item == null && gone >= Drops.NOTHING_TICKS || item != null && item.onGround() && !item.isInWater()) {
			return ToolResult.ok("OK");
		}
		if (item == null) return null;
		ItemFlight flight = ItemFlight.of(item);
		for (int tick = gone; tick < DELAY; tick++) flight = flight.next(player.level());
		if (ItemFlight.pickup(player.getBoundingBox()).intersects(flight.box())) return null;
		return swimTo(flight.at()) ? null : ToolResult.ok("OK");
	}

	/** Goes on toward that place, or answers false and stays where they are when no way there and back is known. */
	private boolean swimTo(Vec3 there) {
		SwimOut.At to = SwimOut.toward(new BoatWaters(player, boat), new LevelGrid(player), at(player.position()), at(there), water);
		input.set(to == null ? Keys.NONE : Keys.FORWARD, to != null && player.isInWater(), false);
		if (to != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(to.x(), there.y, to.z()));
		return to != null;
	}

	private static SwimOut.At at(Vec3 place) {
		return new SwimOut.At(place.x, place.z);
	}

	/** Where the boat floats or lies as an item since it has broken, or null when it has not yet or the player has got it. */
	String dropped() {
		return boat.isRemoved() ? drop().map(one -> BlockSurroundings.text(one.blockPosition())).orElse(null) : null;
	}

	private Optional<ItemEntity> drop() {
		return items().filter(one -> !others.contains(one.getId())).findFirst();
	}

	private Stream<ItemEntity> items() {
		return player.level().getEntitiesOfClass(ItemEntity.class, ItemsAround.area(place), one -> one.getItem().is(item)).stream();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
