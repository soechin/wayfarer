package wayfarer.client.sailing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Names;
import wayfarer.client.world.Obstacle;
import wayfarer.client.world.Sight;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sailing.BoatClick;
import wayfarer.core.sailing.Voyage;

import java.util.List;

/** Puts the boat that the player carries onto the water in front of them. Client thread only. */
final class Launching implements Trip.OneClick {
	/** Vanilla: how high the water stands in a block with none above it ({@code FlowingFluid.getOwnHeight}, 8/9). */
	private static final double SURFACE = 8.0 / 9;
	/** Vanilla: a boat comes to float with its middle where the click has met the water ({@code BoatItem.getBoat}). Design choice: a little farther away it is somebody else's. */
	private static final double NEAR = 0.5;

	private final LocalPlayer player;
	private final Item item;
	private final Vec3 to;
	private final ClientInput input = new RestInput();
	private final BoatClick click = new BoatClick();
	/** The boats that were there before the click, or null before that. */
	private List<AbstractBoat> others;
	private AbstractBoat boat;
	/** What the last click would have met instead of the water, or what is where the boat would come, or null. */
	private String obstacle;

	/** @param corner where its middle is to be, see {@link wayfarer.core.sailing.Waters} */
	Launching(LocalPlayer player, Item item, Pos corner) {
		this.player = player;
		this.item = item;
		to = surface(corner);
	}

	private static Vec3 surface(Pos corner) {
		return new Vec3(corner.x(), corner.y() + SURFACE, corner.z());
	}

	/** Whether no block is between the eyes of a player who stands at that place and that corner, such as the sugar cane that they stand in. */
	static boolean isOpen(LocalPlayer player, Grid grid, Voyage.Start start) {
		Pos place = start.from();
		Vec3 eyes = new Vec3(place.x() + 0.5, Way.Spot.of(grid, place).y() + player.getEyeHeight(Pose.STANDING), place.z() + 0.5);
		return player.level().clip(new ClipContext(eyes, surface(start.corner()), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
	}

	/**
	 * What is where that boat would come, or null. Vanilla puts none there then, not even where a lily pad is, which a boat that floats pushes away ({@code
	 * BoatItem.use}). The player is never in the way of their own, because they put it a block away from them.
	 *
	 * @param unlaunched see {@link Boats#unlaunched}
	 */
	static String obstacle(LocalPlayer player, AbstractBoat unlaunched, Pos corner) {
		return obstacle(player, unlaunched, surface(corner));
	}

	private static String obstacle(LocalPlayer player, AbstractBoat unlaunched, Vec3 at) {
		unlaunched.setPos(at);
		AABB there = unlaunched.getBoundingBox();
		return player.level().getEntities(unlaunched, there, one -> one != player && unlaunched.canCollideWith(one)).stream().findFirst().map(Obstacle::name)
			.orElseGet(() -> player.level().noBlockCollision(unlaunched, there) ? null : "something");
	}

	/** The one that floats there now, once this has worked. */
	AbstractBoat boat() {
		return boat;
	}

	@Override
	public boolean hasClicked() {
		return others != null;
	}

	@Override
	public String doing() {
		return "putting your " + Carried.id(item) + " onto the water";
	}

	@Override
	public Phrase title() {
		return HudText.USING.of(Names.of(item));
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return BoatClick.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		if (others != null) boat = around().stream().filter(one -> !others.contains(one)).findFirst().orElse(null);
		return switch (click.tick(others != null && key().wayfarer$used(), boat != null)) {
			case CLICKING -> press();
			case WAITING -> null;
			case DONE -> ToolResult.ok("launched");
			case BLOCKED -> ToolResult.error(ErrorCode.STUCK, blocked());
			case NOTHING -> ToolResult.error(ErrorCode.STUCK, "no boat came of " + doing() + "; this server may not allow it here", "go to another place on the shore with goto, then"
				+ " call it again");
		};
	}

	private String blocked() {
		if (player.isUnderWater()) return "you have not come up out of the water yet";
		if (Hand.busyWithIt(player) != null) return Hand.busyWithIt(player);
		return obstacle != null ? obstacle + " is in the way of " + doing() : "your hands are busy, such as with breaking a block";
	}

	/** Takes it in hand, looks at the water and clicks. */
	private ToolResult press() {
		int slot = Carried.slot(player, stack -> stack.is(item));
		if (slot < 0) return ToolResult.error(ErrorCode.NO_ITEM, "you no longer carry the " + Carried.id(item), Sailing.GET_ONE);
		Hand.hold(player, slot);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, to);
		// Vanilla: a boat looks for the water by itself, from the eyes of the player (BoatItem.use), and it goes no farther than to the surface.
		if (!player.getMainHandItem().is(item) || player.isUnderWater()) return null;
		// Vanilla: it is put wherever the look ends, also on land.
		BlockHitResult met = Sight.met(player, ClipContext.Fluid.ANY);
		obstacle = met.getLocation().distanceTo(to) < NEAR ? obstacle(player, Boats.unlaunched(player, item), to) : BlockSurroundings.name(player.level(), met.getBlockPos());
		if (obstacle != null) return null;
		others = around();
		key().wayfarer$useInHand();
		return null;
	}

	private List<AbstractBoat> around() {
		return player.level().getEntitiesOfClass(AbstractBoat.class, new AABB(to, to).inflate(NEAR), one -> one.isAlive() && Math.hypot(one.getX() - to.x, one.getZ() - to.z) < NEAR);
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
