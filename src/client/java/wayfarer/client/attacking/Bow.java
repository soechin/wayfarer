package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Hand;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Obstacle;
import wayfarer.client.world.Sight;
import wayfarer.core.observe.Durability;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.Aim;
import wayfarer.core.shooting.Motion;
import wayfarer.core.shooting.ShotRules;

import java.util.Objects;
import java.util.function.Predicate;

/** Draws the bow and shoots. The player stands still meanwhile. When nobody draws on, it is put down, see {@link UseKey#wayfarer$letGo}. Client thread only. */
final class Bow {
	/**
	 * Vanilla: a bow is fully drawn after 20 ticks ({@code BowItem.MAX_DRAW_DURATION}). Design choice: 2 more, because the server may hear of the beginning
	 * later than of the end. Cost: each shot comes that much later.
	 */
	static final int DRAWN = BowItem.MAX_DRAW_DURATION + 2;
	/** Vanilla: what an arrow does at least that flies as fast as from a bow that is fully drawn ({@code AbstractArrow.onHitEntity}), before armor. */
	static final double DAMAGE = 2 * 3;
	/**
	 * How many ticks lie between where the player knows the mark to be and when the arrow begins to fly. Derived: one because they look there in this tick and
	 * shoot in the next one, and one each until the client hears of the server and the server of the client. Cost: over a slow connection it is more, and
	 * arrows at what moves fast miss.
	 */
	private static final int LATE = Motion.AGE + 3;
	/** Design choice: how often the way of an arrow to something that moves is worked out anew. Each time it is off by less than a tenth of before. */
	private static final int ROUNDS = 3;

	/**
	 * What to shoot at.
	 *
	 * @param entity null for a block
	 * @param box    where it was {@link Motion#AGE} ticks ago
	 * @param drift  how far it moves in a tick
	 * @param fits   whether an arrow that goes such a way hits it and nothing that is not to be hit
	 */
	record Mark(Entity entity, AABB box, Vec3 drift, Predicate<ArrowPath> fits) {
	}

	private final LocalPlayer player;
	/** Where the player has looked for it in the last tick, and the tick, as they count them. */
	private Aim aimed;
	private int aimedAt;

	Bow(LocalPlayer player) {
		this.player = player;
	}

	/** The inventory slot with a bow to shoot with, or -1. One that is about to break and too good for that is spared, as with weapons. */
	private static int slot(LocalPlayer player) {
		return Carried.slot(player, item -> item.getItem() instanceof BowItem && !isToRepair(item));
	}

	/** Whether an arrow is about to fly: the bow is drawn, but not for longer than it takes. */
	boolean isBusy() {
		return isDrawing() && player.getTicksUsingItem() <= 2 * DRAWN;
	}

	/** How many ticks it takes until it is fully drawn. */
	int ticksLeft() {
		return isDrawing() ? Math.max(0, DRAWN - player.getTicksUsingItem()) : DRAWN;
	}

	/** Puts it down at once, when it is drawn. */
	void lower() {
		if (isDrawing()) ((UseKey) Minecraft.getInstance()).wayfarer$letGo();
	}

	private boolean isDrawing() {
		return player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem;
	}

	private static boolean isToRepair(ItemStack item) {
		Integer uses = Carried.uses(item);
		return uses != null && Durability.toRepair(Carried.precious(item), item.isEnchanted(), uses);
	}

	/** What the player is missing to shoot, or null. */
	static ToolResult unarmed(LocalPlayer player) {
		int slot = slot(player);
		return ShotRules.unarmed(slot >= 0, slot >= 0 && !player.getProjectile(player.getInventory().getItem(slot)).isEmpty());
	}

	/** Whether the player has a bow that they can take in hand now, and an arrow for it. */
	static boolean isReady(LocalPlayer player) {
		return unarmed(player) == null && (Inventory.isHotbarSlot(slot(player)) || !Hand.showsItems());
	}

	/** How many arrows the player carries. */
	static int arrows(LocalPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().filter(item -> item.is(ItemTags.ARROWS)).mapToInt(ItemStack::getCount).sum()
			+ (player.getOffhandItem().is(ItemTags.ARROWS) ? player.getOffhandItem().getCount() : 0);
	}

	/** Where to look to hit it from here, or null. */
	static Aim aim(LocalPlayer player, Mark mark) {
		Vec3 start = ArrowPath.start(player);
		return Sight.points(mark.box()).stream().map(point -> aim(start, point, mark.drift())).filter(Objects::nonNull)
			.filter(aim -> mark.fits().test(path(player, aim, mark, LATE))).findFirst().orElse(null);
	}

	/** What an arrow to the middle of a mark that is no mob is not to meet, such as {@code iron_bars at 1,2,3}, or null when that is too far away for any. */
	static String obstacle(LocalPlayer player, Mark mark) {
		Aim aim = aim(ArrowPath.start(player), mark.box().getCenter(), mark.drift());
		if (aim == null) return null;
		ArrowPath path = path(player, aim, mark, LATE);
		return path.met().stream().filter(one -> one != mark.entity() && !MobFacts.mayBeShot(player, one, null)).findFirst().map(Obstacle::name)
			.orElseGet(() -> path.block() == null ? null : BlockSurroundings.name(player.level(), path.block().getBlockPos()));
	}

	private static Aim aim(Vec3 start, Vec3 point, Vec3 drift) {
		Aim aim = new Aim(0, 0, 0);
		for (int i = 0; i < ROUNDS && aim != null; i++) {
			Vec3 way = point.add(drift.scale(LATE + aim.ticks())).subtract(start);
			aim = way.length() > Aim.FARTHEST ? null : Aim.at(way.x, way.y, way.z);
		}
		return aim;
	}

	private static ArrowPath path(LocalPlayer player, Aim aim, Mark mark, int late) {
		return ArrowPath.of(player, aim.yaw(), aim.pitch(), mark.entity(), mark.box(), mark.drift(), late);
	}

	/**
	 * Goes on with a shot in this tick: takes the bow in hand, draws it, and shoots once it is drawn and an arrow would hit. Vanilla: the server shoots where it
	 * knows the player to look, which it is told at the end of a tick. So what counts is where they have looked in the last one.
	 *
	 * @return whether an arrow flies now
	 */
	boolean draw(Mark mark) {
		UseKey key = (UseKey) Minecraft.getInstance();
		boolean drawing = isDrawing();
		// The last shot may have broken it.
		int slot = slot(player);
		if (!drawing && (slot < 0 || !Hand.hold(player, slot))) return false;
		if (drawing && player.getTicksUsingItem() >= DRAWN && aimed != null && aimedAt == player.tickCount - 1
			&& mark.fits().test(path(player, aimed, mark, LATE - 1))) {
			key.wayfarer$loose();
			aimed = null;
			return true;
		}
		if (drawing) key.wayfarer$hold();
		else key.wayfarer$useInHand();
		aimed = aim(player, mark);
		aimedAt = player.tickCount;
		if (aimed != null) {
			player.setYRot((float) aimed.yaw());
			player.setXRot((float) aimed.pitch());
		}
		return false;
	}
}
