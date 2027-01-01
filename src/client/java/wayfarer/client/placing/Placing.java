package wayfarer.client.placing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Hand;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.LateScreens;
import wayfarer.client.control.MouseHold;
import wayfarer.client.control.OwnScreens;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Brink;
import wayfarer.client.world.Containers;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.Names;
import wayfarer.client.world.OtherPlayers;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Sight;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Edge;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import java.util.function.Predicate;

/** Places blocks where the player can see and reach, one {@link Place} at a time. Client thread only. */
public final class Placing {
	/**
	 * How long the player may take to get back onto a block before the reply. Derived: to land takes 12 ticks at most (steps of
	 * {@code Body.jumpHeight}), and to walk back from the edge 10, for 0.6 blocks at 0.065 a tick. Design choice: three times that,
	 * for one who is slowed down. Cost: one who is held back at the edge gets the reply later, and while still there.
	 */
	private static final int ENDING_TICKS = 30;
	/**
	 * Design choice: how far the look may turn in the tick before the click, in degrees. The server goes by the look at the end of
	 * the last tick to turn a block, and the client by the one now. Cost: a player who still slides at the edge waits for some ticks.
	 */
	private static final float STEADY = 5;

	private final PlayerControl control;

	public Placing(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the block can be placed, and starts placing it until {@code cancelled} is done.
	 */
	public Started start(BlockPos pos, WantedBlock block, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSneakAnd("place");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Ready ready = ready(player, pos, block);
		if (ready.action() != null) return control.start(player, ready.action(), cancelled);
		return Started.refused(() -> Hindrance.of(player, pos, true, ready(player, pos, block).answer()));
	}

	/** Checks whether the player can place the block from where they are. They sneak for it. A chest becomes half of a large one where it can, unless {@code block} says something else. */
	public static Ready ready(LocalPlayer player, BlockPos pos, WantedBlock block) {
		Predicate<BlockState> named = placed -> Supplies.isNamed(placed, block.id()) && block.matches(BlockSurroundings.properties(placed));
		return ready(player, pos, block, placed -> named.test(placed) && otherHalf(player, pos, named, placed) == null);
	}

	/**
	 * Where the single chest is with which a chest would stand as wanted as half of a large one, or null.
	 *
	 * @param placed what would come there instead; for all but a single chest, there is none
	 */
	private static BlockPos otherHalf(LocalPlayer player, BlockPos pos, Predicate<BlockState> wanted, BlockState placed) {
		return Containers.halves(player.level(), pos, placed).filter(wanted).map(half -> ChestBlock.getConnectedBlockPos(pos, half)).findFirst().orElse(null);
	}

	/**
	 * What a click would put into a place if the player looked along {@code look}, whether they are there and see that point or not; null if the block does
	 * not hold there or something other than their body is in the way.
	 *
	 * @param hit    a point on a block, which is taken to be there although it may still be missing
	 * @param itself whether the block comes to where that one is, as the second one of two slabs does, rather than beside it
	 */
	public static BlockState imagined(LocalPlayer player, ItemStack item, BlockHitResult hit, Vec3 look, boolean itself) {
		return Spot.imagined(player, item, hit, look, itself);
	}

	/** Whether a click on a point that the player sees with the eyes at {@code eye} brings the block to {@code pos} so that it stands as wanted. */
	public static boolean brings(LocalPlayer player, Vec3 eye, BlockPos pos, ItemStack item, BlockHitResult hit, Predicate<BlockState> wanted) {
		Spot spot = Spot.click(player, eye, null, pos, item, hit);
		return spot != null && spot.isAs(wanted);
	}

	/**
	 * The same as {@link #ready(LocalPlayer, BlockPos, WantedBlock)}, for one who decides differently when it stands as wanted.
	 *
	 * @param block the id of the item, and what replies are to say of how it stands
	 */
	public static Ready ready(LocalPlayer player, BlockPos pos, WantedBlock block, Predicate<BlockState> wanted) {
		ItemStack item = Supplies.stack(player, block.id());
		if (item.isEmpty()) return Ready.answered(missing(player, block));
		if (Supplies.goesOnWater(item)) {
			return Ready.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, block.id() + " goes on water, which place_block cannot click on",
				"use one of the other blocks you carry"));
		}
		ToolResult refused = refusal(player, pos, block, wanted, item, Spot.find(player, pos, item, wanted), false);
		return refused != null ? Ready.answered(refused) : Ready.to(new Place(player, pos, block, wanted));
	}

	/**
	 * Placing one block. The player sneaks and stands still, jumps on the spot when the block goes where they stand, or walks to the
	 * edge of the block they stand on to see its side.
	 */
	private static final class Place implements Action {
		private final LocalPlayer player;
		private final BlockPos pos;
		private final WantedBlock block;
		private final Predicate<BlockState> wanted;
		private final SneakInput input = new SneakInput();
		private final ClickProgress progress = new ClickProgress();
		/** Whether the click opens a screen, as that of a sign does. */
		private boolean opens;
		private final MouseHold mouse = new MouseHold();
		private final BlockPos from;
		/** What was in the place before the last click. */
		private BlockState before;
		/** What the last click was to put there, or null before the first one. */
		private BlockState placed;
		/** What the next click is to put there, or null when that is not known, or the last click may still have done it. */
		private BlockState coming;
		/** Whether that does not stay there, as sand without a block below. */
		private boolean comesDown;
		/** Whether the player has jumped for it. */
		private boolean jumped;
		/** The edge over which the player has leaned out for it, or null. */
		private Brink brink;
		/** Whether they have seen where to click. */
		private boolean seen;
		/** The look at the end of the last tick, or null before the first one. */
		private Vec2 look;
		private int ending;
		/** Whether the server has confirmed the block. */
		private boolean confirmed;
		/** The reply, once it is clear that the block does not get there. */
		private ToolResult failed;

		Place(LocalPlayer player, BlockPos pos, WantedBlock block, Predicate<BlockState> wanted) {
			this.player = player;
			this.from = player.blockPosition();
			this.pos = pos;
			this.block = block;
			this.wanted = wanted;
		}

		@Override
		public String doing() {
			return "placing " + name();
		}

		@Override
		public Phrase title() {
			return HudText.PLACING.of(Names.of(Supplies.item(block.id())));
		}

		@Override
		public Work work() {
			return coming == null ? null : Work.placing(pos, coming);
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return ClickProgress.MAX_TICKS + ENDING_TICKS;
		}

		@Override
		public ToolResult tick() {
			input.rest();
			mouse.remember();
			coming = null;
			if (failed == null && !confirmed) failed = place();
			if (failed != null || confirmed) OwnScreens.forget();
			if (failed == null && !confirmed || !settled() && ending++ < ENDING_TICKS) return null;
			return confirmed ? placed() : failed;
		}

		/** Whether the player has landed, and has a block below the middle of the body; if not, brings them back onto the last one. */
		private boolean settled() {
			if (!player.onGround()) return !jumped && brink == null;
			if (brink == null) return true;
			LevelGrid grid = new LevelGrid(player);
			Pos beyond = BlockSurroundings.pos(brink.beyond());
			// The server confirms sand before it falls.
			if (!comesDown && grid.holds(grid.placeOn(beyond), player.getY())) return true;
			Pos block = BlockSurroundings.pos(brink.floor());
			Motion motion = PlayerMotion.of(player);
			player.setYRot(brink.out().getOpposite().toYRot());
			input.walk(Edge.back(motion, block, beyond));
			return Edge.isBack(motion, block, beyond);
		}

		/** Goes on with placing the block; answers why that is no longer possible, or null. */
		private ToolResult place() {
			return switch (goOn()) {
				case CLICKING -> aim(player.level().getBlockState(pos));
				case CONFIRMING -> null;
				case DONE -> {
					confirmed = true;
					closeSign();
					yield null;
				}
				case BLOCKED -> notPlaced(busy() != null ? busy()
					: brink != null && !seen ? "you did not get to the edge of the block you stand on, where you could see its side"
					: jumped ? "a jump did not get you out of " + BlockSurroundings.text(pos) + ", or something else is in the way, such as a mob"
					: OtherPlayers.inTheWay(player, pos, name()));
				case TAKEN_BACK -> notPlaced("the server took " + name() + " back; it may not allow placing blocks here");
				case UNCONFIRMED -> {
					closeSign();
					yield notPlaced("the server did not answer whether " + name() + " is placed");
				}
			};
		}

		private ClickProgress.State goOn() {
			// Not whether it is the block itself: a sponge becomes a wet one, and a second slab makes a double one of the first.
			boolean there = comesDown || !player.level().getBlockState(pos).equals(before);
			BlockChanges changes = (BlockChanges) player.level();
			return progress.tick(clicked(), there, changes.wayfarer$lastSent(), changes.wayfarer$acknowledged());
		}

		/** Whether the server has been sent the click. */
		private boolean clicked() {
			return ((UseKey) Minecraft.getInstance()).wayfarer$used() && placed != null;
		}

		/**
		 * Closes the screen to write on a sign, which would hold up the next block. The server opens it before it confirms the sign,
		 * and lets others write on the sign only once it is closed. If the server has yet to open it, that is done as soon as it has.
		 */
		private void closeSign() {
			if (!clicked() || !(placed.getBlock() instanceof SignBlock)) return;
			if (Minecraft.getInstance().gui.screen() instanceof AbstractSignEditScreen sign) mouse.close(sign);
			else LateScreens.expect(player, AbstractSignEditScreen.class, mouse, new BlockClick(player, pos, name(), true));
		}

		/** The server may have turned the block in another way than the client expected, so the reply tells what is there now. */
		private ToolResult placed() {
			BlockPos now = player.blockPosition();
			BlockState there = player.level().getBlockState(pos);
			BlockState state = comesDown || there.isAir() ? placed : there;
			BlockPos otherHalf = Containers.otherHalf(player.level(), pos);
			return ToolResult.ok(Kv.of("OK")
				.put("placed", block.describe(BlockSurroundings.id(state), BlockSurroundings.properties(state))).put("pos", BlockSurroundings.text(pos))
				.put("other_half", otherHalf == null ? null : BlockSurroundings.text(otherHalf))
				.put("you", now.equals(from) ? null : BlockSurroundings.text(now)).put("falls", comesDown ? true : null)
				.put("left", CarriedBlocks.told(Supplies.left(player, block.id()))));
		}

		/** Takes the block in hand, looks at the spot and clicks on it; answers why that is no longer possible, or null. */
		private ToolResult aim(BlockState now) {
			ItemStack item = Supplies.stack(player, block.id());
			if (item.isEmpty()) return missing(player, block);
			Spot spot = Spot.find(player, pos, item, wanted);
			ToolResult refused = refusal(player, pos, block, wanted, item, spot, jumped && !player.onGround());
			if (refused != null) return refused;
			coming = spot.placed();
			Supplies.hold(player, block.id());
			boolean steady = look(spot);
			boolean busy = busy() != null;
			if (spot.brink() != null) {
				// In the air, sneaking does not hold the player back at the edge.
				if (!busy && player.onGround()) leanOut(spot.brink());
				return null;
			}
			seen = true;
			// Without a block to place, a mob is in the way. With something else in hand, the click would use that.
			if (spot.placed() == null || !input.aimed() || !steady || !Supplies.is(player.getMainHandItem(), block.id())) return null;
			if (spot.bodyInIt()) {
				if (!busy) {
					input.jump();
					jumped = true;
				}
				return null;
			}
			opens = spot.placed().getBlock() instanceof SignBlock;
			if (busy() != null) return null;
			before = now;
			placed = coming;
			comesDown = BlockSurroundings.comesDown(player.level(), pos, placed);
			// Without the click, it is one that the player has open.
			if (placed.getBlock() instanceof SignBlock) OwnScreens.expect(screen -> clicked() && screen instanceof AbstractSignEditScreen);
			((UseKey) Minecraft.getInstance()).wayfarer$use(spot.hit().getBlockPos(), spot.hit().getDirection());
			return null;
		}

		/** What keeps the player from clicking, or null. */
		private String busy() {
			return opens ? Hand.busyToOpen(player) : Hand.busyWithIt(player);
		}

		/** Looks at the spot, or on the way to the edge straight back at the block; answers whether that is as in the last tick. */
		private boolean look(Spot spot) {
			player.lookAt(EntityAnchorArgument.Anchor.EYES, player.getEyePosition().add(spot.look()));
			// Edge counts on it, also when the spot is on another block than the one they stand on.
			if (spot.brink() != null) player.setYRot(spot.brink().out().getOpposite().toYRot());
			Vec2 last = look;
			look = new Vec2(player.getXRot(), player.getYRot());
			return last != null && Mth.degreesDifferenceAbs(last.x, look.x) <= STEADY && Mth.degreesDifferenceAbs(last.y, look.y) <= STEADY;
		}

		private void leanOut(Brink over) {
			brink = over;
			input.walk(Edge.out(PlayerMotion.of(player), BlockSurroundings.pos(over.floor()), BlockSurroundings.pos(over.beyond())));
		}

		/** Once the server has been told of the click, it goes on with it, so the reply says how far that has got. */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (confirmed) return placed();
			ClickProgress.State state = goOn();
			if (failed == null) closeSign();
			OwnScreens.forget();
			return state == ClickProgress.State.DONE ? placed() : why.reply(ClickProgress.soFar(doing(), state), ErrorCode.NOT_PLACED);
		}

		private String name() {
			return block.id() + " at " + BlockSurroundings.text(pos);
		}

		private static ToolResult notPlaced(String reason) {
			return ToolResult.error(ErrorCode.NOT_PLACED, reason);
		}
	}

	private static ToolResult missing(LocalPlayer player, WantedBlock block) {
		if (player.hasInfiniteMaterials()) return Supplies.exists(player, block.id()) ? CarriedBlocks.noRoom(block.id()) : CarriedBlocks.unknown(block.id());
		return ToolResult.error(ErrorCode.NO_ITEM, CarriedBlocks.missing(block.id(), Supplies.all(player)), CarriedBlocks.instead(block.id()));
	}

	/**
	 * Why the block cannot be placed now, or null.
	 *
	 * @param wanted  whether a block stands as it is to
	 * @param item    the block as an item, from the inventory
	 * @param spot    where to click, or null if there is no such spot
	 * @param jumping whether the player is in the air because they jump out of the place
	 */
	private static ToolResult refusal(LocalPlayer player, BlockPos pos, WantedBlock block, Predicate<BlockState> wanted, ItemStack item, Spot spot,
			boolean jumping) {
		// Whoever sees from here what to click on beside an empty place sees into it, be it only through a narrow gap.
		boolean seen = spot != null && spot.brink() == null && BlockSurroundings.nothing(player.level(), pos);
		ToolResult hidden = seen ? null : Sight.hidden(player, spot == null ? SneakInput.eyes(player) : spot.eye(), pos, spot != null);
		if (hidden != null) return hidden;
		PlaceRules.Place place = BlockSurroundings.place(player, pos, block.id(), spot == null, spot == null ? null : spot.placed(),
			spot != null && spot.bodyInIt(), jumping, spot == null ? null : spot.brink(), spot == null ? null : spot.half());
		String rule = PlaceRules.refusal(place);
		if (rule != null) return ToolResult.error(ErrorCode.NOT_ALLOWED, rule, PlaceRules.hint(place));
		if (spot.placed() == null || spot.isAs(wanted)) return null;
		BlockPos otherHalf = otherHalf(player, pos, wanted, spot.placed());
		return otherHalf != null ? PlaceRules.staysSingle(block, BlockSurroundings.text(otherHalf)) : notAs(block, item.getItem(), Spot.ways(player, pos, item));
	}

	/** The answer when the block can be placed, but not so that it stands as wanted. */
	private static ToolResult notAs(WantedBlock block, Item item, List<BlockState> ways) {
		// An item can be several blocks, such as a torch on the floor and one on a wall.
		String unknown = block.unknown(Item.BY_BLOCK.entrySet().stream().filter(entry -> entry.getValue() == item)
			.flatMap(entry -> entry.getKey().getStateDefinition().getProperties().stream()).map(Property::getName).distinct().sorted().toList());
		if (unknown != null) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, unknown);
		List<Map<String, String>> named = ways.stream().filter(way -> Supplies.isNamed(way, block.id())).map(BlockSurroundings::properties).toList();
		return ToolResult.error(ErrorCode.CANNOT_REACH, named.isEmpty() ? block.becomes(ways.stream().map(BlockSurroundings::id).distinct().toList()) : block.instead(named),
			"place a block beside, below or above the place to put this one against, then call it again");
	}
}
