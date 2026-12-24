package wayfarer.client.dropping;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.InventoryChange;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.dropping.DropRules;
import wayfarer.core.dropping.DropRules.Choice;
import wayfarer.core.dropping.DropRules.Landing;
import wayfarer.core.dropping.DropRules.Part;
import wayfarer.core.dropping.DropRules.Stack;
import wayfarer.core.dropping.DropRules.Way;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Throws away what the player carries, one {@link Throwing} at a time. Client thread only. */
public final class Dropping {
	private final PlayerControl control;

	public Dropping(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether it can be thrown away from here, and starts doing it until {@code cancelled} is done.
	 *
	 * @param name   id of the item
	 * @param count  how many of it, or null for all
	 * @param target the block to throw it toward, or null for anywhere
	 */
	public Started start(String name, Integer count, BlockPos target, Future<?> cancelled) {
		// Vanilla: the server ignores the clicks of a spectator into a menu (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("drop items");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		return control.start(player, new Throwing(player, item, count, target).ready(), cancelled);
	}

	private static final class Throwing extends InventoryChange {
		/** Vanilla: what stands for the button when an item is thrown out of a slot, for one of it and for all ({@code AbstractContainerMenu.doClick}). */
		private static final int ONE = 0;
		private static final int ALL = 1;
		/**
		 * Design choice: ahead, and up for what is behind an edge or a step. Derived: of the angles in steps of 5 degrees, 55 most often gets an
		 * item up a stairway that the player has dug, onto the second step. Down is of no use without a target. Cost: a way out between
		 * these is not found.
		 */
		private static final List<Float> PITCHES = List.of(0F, -30F, -55F);
		private static final List<Float> PITCHES_TO_TARGET = List.of(0F, -30F, -55F, 30F, 60F);

		private final Item item;
		private final Integer count;
		private final BlockPos target;
		private List<Part> parts;
		/** What was in the slots of the parts before. */
		private List<Integer> before;
		private Vec2 look;
		private String lands;

		Throwing(LocalPlayer player, Item item, Integer count, BlockPos target) {
			super(player, ErrorCode.NOT_DROPPED);
			this.item = item;
			this.count = count;
			this.target = target;
		}

		@Override
		public String doing() {
			return "dropping " + Carried.id(item);
		}

		@Override
		protected ToolResult prepare() {
			Choice choice = DropRules.choose(Carried.id(item), count, IntStream.range(0, Inventory.INVENTORY_SIZE).mapToObj(this::stack).toList());
			if (choice.answer() != null) return choice.answer();
			parts = choice.parts();
			before = parts.stream().map(this::left).toList();
			Flight flight = new Flight(player);
			List<Vec2> looks = looks(flight.hand());
			List<Landing> landings = looks.stream().map(look -> landing(flight, look)).toList();
			Way way = DropRules.way(landings, target == null ? null : BlockSurroundings.text(target));
			if (way.answer() != null) return way.answer();
			look = looks.get(way.landing());
			lands = landings.get(way.landing()).pos();
			return null;
		}

		private Stack stack(int slot) {
			ItemStack stack = player.getInventory().getItem(slot);
			return new Stack(Carried.id(stack.getItem()), stack.getCount(), stack.getEnchantments().size(), Carried.uses(stack));
		}

		/** How many of the item are in the slot of the part. */
		private int left(Part part) {
			ItemStack stack = player.getInventory().getItem(part.stack());
			return stack.is(item) ? stack.getCount() : 0;
		}

		/** Every way it could be thrown: how far down and which way the player looks. */
		private List<Vec2> looks(Vec3 hand) {
			if (target == null) {
				return Stream.of(Direction.Plane.HORIZONTAL.stream().map(Direction::toYRot), Direction.Plane.HORIZONTAL.stream().map(side -> side.toYRot() + 45))
					.flatMap(yaws -> yaws).flatMap(yaw -> PITCHES.stream().map(pitch -> new Vec2(pitch, yaw))).toList();
			}
			Vec3 way = Vec3.atCenterOf(target).subtract(hand);
			return PITCHES_TO_TARGET.stream().map(pitch -> new Vec2(pitch, way.rotation().y)).toList();
		}

		private Landing landing(Flight flight, Vec2 look) {
			Vec3 way = Vec3.directionFromRotation(look);
			Vec3 end = flight.end(way);
			return new Landing(Coords.block(end.x, end.y, end.z), end.distanceTo(target == null ? player.position() : Vec3.atCenterOf(target)),
				flight.comesBack(way));
		}

		/**
		 * Looks where it is to go and throws it. Vanilla: the server throws it where it knows the player to look. It would hear of that only
		 * at the end of the tick ({@code LocalPlayer.sendPosition}), so it is told at once.
		 */
		@Override
		protected void move() {
			player.setXRot(look.x);
			player.setYRot(look.y);
			player.connection.send(new ServerboundMovePlayerPacket.Rot(look.y, look.x, player.onGround(), player.horizontalCollision));
			for (int i = 0; i < parts.size(); i++) {
				Part part = parts.get(i);
				if (part.count() == before.get(i)) {
					click(part.stack(), ALL, ContainerInput.THROW);
				} else {
					// As a player does who presses the key once for each. Cost: they fly one by one, up to 63 of them.
					for (int thrown = 0; thrown < part.count(); thrown++) click(part.stack(), ONE, ContainerInput.THROW);
				}
			}
		}

		@Override
		protected boolean moved() {
			return IntStream.range(0, parts.size()).allMatch(i -> left(parts.get(i)) <= before.get(i) - parts.get(i).count());
		}

		@Override
		protected ToolResult done() {
			return ToolResult.ok(Kv.of("OK").put("dropped", Carried.id(item)).put("n", parts.stream().mapToInt(Part::count).sum()).put("pos", lands)
				.put("left", Carried.count(player, item)).put("free", Carried.free(player)));
		}
	}
}
