package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.EyeFlight;
import wayfarer.core.using.EyeProgress;
import wayfarer.core.using.EyeRules;
import wayfarer.core.using.EyeWays;

import java.util.List;
import java.util.function.Predicate;

/**
 * Throwing one ender eye and following it until it is known what has become of it. The player stands still. There is only one click, so
 * there is never a second eye.
 */
final class ThrowingEye implements Action {
	/** Vanilla: degrees of the head when it looks straight up. No eye flies when the player looks at the frame of an end portal. */
	private static final float UP = -90;
	/**
	 * Design choice: how near to the player the eye is looked for, and near to where the eye was last what is left of it, in blocks. Derived:
	 * the eye takes 15 ticks for the first 3 blocks. Cost: when another player beside this one throws one at the same time, that can be taken for it.
	 */
	private static final double AROUND = 3;
	/**
	 * Vanilla: an item joins another of its kind that is half a block away ({@code ItemEntity.mergeWithNeighbours}). Design choice: looked for
	 * within this many blocks, as the client can be a tick behind. Cost: when the eye is destroyed this near to another one, that is taken for it.
	 */
	private static final double JOINED = 1;
	/** Vanilla: slower than this an item on the ground lies still, squared ({@code ItemEntity.tick}). */
	private static final double STILL = 1e-5;

	private final LocalPlayer player;
	private final EyeWays ways;
	private final ClientInput input = new RestInput();
	private final ClickProgress click = new ClickProgress();
	private final EyeProgress progress = new EyeProgress();
	/** The eyes in the air before the click, or null before that. */
	private List<EyeOfEnder> others;
	/** How many the player carried before the click. */
	private int before;
	/** The eye that was thrown, or null before it is there. */
	private EyeOfEnder eye;
	private Vec3 from;
	private Vec3 last;
	/** How many the player carries while it flies. */
	private int carried;
	/** What it has become, or null. */
	private ItemEntity item;

	/** @param ways those of the eyes that were thrown before */
	ThrowingEye(LocalPlayer player, EyeWays ways) {
		this.player = player;
		this.ways = ways;
	}

	@Override
	public String doing() {
		return thrown() ? "following the ender_eye that you threw" : "throwing an ender_eye";
	}

	@Override
	public Phrase title() {
		return (thrown() ? HudText.FOLLOWING_EYE : HudText.THROWING_EYE).of();
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return ClickProgress.MAX_TICKS + EyeProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		look();
		BlockChanges changes = (BlockChanges) player.level();
		boolean clicked = others != null && key().wayfarer$used();
		return switch (click.tick(clicked, thrown(), changes.wayfarer$lastSent(), changes.wayfarer$acknowledged())) {
			case CLICKING -> throwIt();
			case CONFIRMING -> null;
			case DONE -> progress.over(seen()) ? followed() : null;
			case BLOCKED -> notUsed(Hand.busyWithIt(player) != null ? Hand.busyWithIt(player) : "the player's hands are busy, such as with breaking a block");
			case TAKEN_BACK -> EyeRules.noneFlew();
			case UNCONFIRMED -> notUsed("the server did not answer whether " + doing() + " has worked");
		};
	}

	/** Takes an eye in hand and throws it; answers why that is no longer possible, or null. */
	private ToolResult throwIt() {
		ToolResult missing = Using.gone(player, Items.ENDER_EYE);
		if (missing != null) return missing;
		Hand.hold(player, Carried.slot(player, stack -> stack.is(Items.ENDER_EYE)));
		if (!player.getMainHandItem().is(Items.ENDER_EYE)) return null;
		player.setXRot(UP);
		others = around(EyeOfEnder.class, player.position(), AROUND, _ -> true);
		before = Carried.count(player, Items.ENDER_EYE);
		key().wayfarer$useInHand();
		return null;
	}

	/**
	 * Vanilla: the server tells how many are left ({@code ServerPlayer.tick}) before it answers the click ({@code ServerGamePacketListenerImpl.tick}),
	 * because {@code MinecraftServer.tickChildren} comes to the worlds before the connections. In creative, none is used up.
	 */
	private boolean thrown() {
		return eye != null || Carried.count(player, Items.ENDER_EYE) < before;
	}

	/** Finds the eye once it is there, and sees where it is, and then the item that it has become. */
	private void look() {
		if (eye == null && others != null) {
			eye = around(EyeOfEnder.class, player.position(), AROUND, one -> !others.contains(one)).stream().findFirst().orElse(null);
			from = eye == null ? null : eye.position();
		}
		if (eye == null) return;
		if (!eye.isRemoved()) {
			last = eye.position();
			carried = Carried.count(player, Items.ENDER_EYE);
		} else if (item == null) {
			// Vanilla numbers entities in the order in which they come (ServerLevel.getNextEntityId), so one that lay there before has a lower number.
			item = lying(last, AROUND, one -> one.getId() > eye.getId());
		}
	}

	/** An ender eye there that is an item, or null. */
	private ItemEntity lying(Vec3 at, double within, Predicate<ItemEntity> which) {
		return around(ItemEntity.class, at, within, one -> one.getItem().is(Items.ENDER_EYE) && which.test(one)).stream().findFirst().orElse(null);
	}

	private <E extends Entity> List<E> around(Class<E> type, Vec3 at, double within, Predicate<E> which) {
		return player.level().getEntitiesOfClass(type, new AABB(at, at).inflate(within), which);
	}

	private EyeProgress.Eye seen() {
		if (eye == null) return EyeProgress.Eye.UNSEEN;
		if (!eye.isRemoved()) return EyeProgress.Eye.FLYING;
		if (pickedUp()) return EyeProgress.Eye.SETTLED;
		if (item == null || item.isRemoved()) return EyeProgress.Eye.GONE;
		return item.onGround() && item.getDeltaMovement().horizontalDistanceSqr() < STILL ? EyeProgress.Eye.LYING : EyeProgress.Eye.FALLING;
	}

	private boolean pickedUp() {
		return eye.isRemoved() && Carried.count(player, Items.ENDER_EYE) > carried;
	}

	private ToolResult followed() {
		EyeFlight flight = eye == null ? null : flight(eye.isRemoved());
		return flight != null && flight.clear() ? told(flight) : EyeRules.unclear();
	}

	private EyeFlight flight(boolean ended) {
		return new EyeFlight(new EyeFlight.Point(from.x, from.y, from.z), new EyeFlight.Point(last.x, last.y, last.z), ended);
	}

	private ToolResult told(EyeFlight flight) {
		Kv reply = Kv.of("OK").put("used", Carried.id(Items.ENDER_EYE));
		ways.tell(reply, flight, player.level().dimension().identifier().toString(), player.getBlockY());
		return ToolResult.ok(reply.put("eye", fate(flight.ended())).put("left", Carried.count(player, Items.ENDER_EYE)));
	}

	/** Where the eye lies, or what else has become of it, or null when that is not known. */
	private String fate(boolean ended) {
		if (pickedUp()) return "picked_up";
		// An item that is gone has been destroyed, as by lava, or it has joined another one.
		ItemEntity there = item != null && item.isRemoved() ? lying(item.position(), JOINED, _ -> true) : item;
		if (there != null) return BlockSurroundings.text(there.blockPosition());
		return ended ? "broken" : null;
	}

	/** Cost: once the server has been told of the click, the eye flies, also when the reply does not know of it. */
	@Override
	public ToolResult interrupted(Interruption why) {
		look();
		EyeFlight flight = eye == null ? null : flight(false);
		return flight != null && flight.clear() ? told(flight) : why.reply(doing(), ErrorCode.NOT_USED);
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}

	private static ToolResult notUsed(String reason) {
		return ToolResult.error(ErrorCode.NOT_USED, reason);
	}
}
