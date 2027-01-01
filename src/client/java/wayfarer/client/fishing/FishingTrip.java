package wayfarer.client.fishing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.mixin.FishingHookAccessor;
import wayfarer.client.world.ArrivingItem;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.core.fishing.CastProgress;
import wayfarer.core.fishing.CastProgress.Line;
import wayfarer.core.fishing.Catches;
import wayfarer.core.fishing.FishProgress;
import wayfarer.core.fishing.FishRules;
import wayfarer.core.fishing.FishRules.Choice;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/** Casts and reels in from one place until there are enough catches, or it is time to answer. The player stands still. */
final class FishingTrip implements Action {
	private final LocalPlayer player;
	private final ClientInput input = new RestInput();
	private final FishProgress progress;
	private final Catches catches = new Catches();
	private CastProgress cast = new CastProgress();
	/** Whether the use key was asked for in the last tick. */
	private boolean pressing;
	/** How to look for the next cast, and where the player stood when that was found, or null. */
	private Vec2 look;
	private Vec3 from;
	/** What comes with the line, once it is being reeled in, or null. Vanilla: nothing does when the bobber was not in the water. */
	private ArrivingItem haul;
	private boolean in;
	/** What the call ends with once the line is in because the bobber was not in the water, or null. */
	private ToolResult strayed;

	FishingTrip(LocalPlayer player, int count) {
		this.player = player;
		progress = new FishProgress(count);
	}

	@Override
	public String doing() {
		return "fishing";
	}

	@Override
	public Phrase title() {
		return HudText.FISHING.of();
	}

	@Override
	public ClientInput input() {
		return input;
	}

	/** The player can need another rod when this one is about to break, and one in the off hand keeps the bobber out, see {@link #reelIn}. */
	@Override
	public boolean spares(ItemStack stack) {
		return !stack.is(Items.FISHING_ROD);
	}

	/** Right before the line comes in, so that the player has their shield while they wait for a bite. */
	@Override
	public boolean bringsExperience() {
		return line() == Line.BITING;
	}

	@Override
	public int maxTicks() {
		return FishProgress.MAX_TICKS;
	}

	@Override
	public boolean windsUp() {
		progress.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		progress.tick();
		if (in) return follow();
		boolean made = pressing && key().wayfarer$used();
		pressing = false;
		return switch (cast.tick(line(), made, progress.late())) {
			case CASTING -> cast();
			case WAITING -> null;
			case REELING -> reelIn();
			case IN -> {
				in = true;
				yield follow();
			}
			case GONE -> notCaught("the bobber is gone, such as because the user took something else in hand");
			case BLOCKED -> notCaught(Hand.busyWithIt(player) != null ? Hand.busyWithIt(player) : "your hands are busy, such as with breaking a block");
			case UNCONFIRMED -> notCaught("the server did not answer the click with the fishing_rod; it may not allow it");
		};
	}

	/** Chooses the rod and the water for the next cast; answers the reply when there is none, or null. */
	ToolResult prepare() {
		ItemStack held = player.getMainHandItem();
		ToolResult end = progress.end(catches, Carried.free(player), rod(), held.is(Items.FISHING_ROD) ? Carried.uses(held) : null);
		if (end != null) return end;
		if (look != null && player.position().equals(from)) return null;
		Waters.Found water = Waters.find(player);
		look = water.look();
		if (look != null) catches.treasure(water.treasure());
		from = player.position();
		return water.answer() == null ? null : catches.addTo(water.answer());
	}

	private Choice rod() {
		return FishRules.rod(player.getInventory().getNonEquipmentItems().stream().map(Carried::stack).toList(), player.getInventory().getSelectedSlot());
	}

	private ToolResult cast() {
		if (Hand.busy(player) != null) return null;
		ToolResult end = prepare();
		if (end != null) return end;
		if (!Hand.hold(player, rod().stack())) return null;
		player.setXRot(look.x);
		player.setYRot(look.y);
		press();
		return null;
	}

	/**
	 * Vanilla: with a bobber out there, the same key takes it in ({@code FishingRodItem.use}). A rod in the off hand keeps it out, whatever is in
	 * the other one by now ({@code FishingHook.shouldStopFishing}). So the rod is taken in hand again, as for a cast: the key would use anything else.
	 */
	private ToolResult reelIn() {
		if (Hand.busy(player) != null) return null;
		Choice rod = rod();
		if (rod.answer() != null) return catches.addTo(rod.answer());
		if (!Hand.hold(player, rod.stack())) return null;
		if (cast.strayed()) strayed = stray(player.fishing);
		else haul = haul();
		press();
		return null;
	}

	/** What comes with the line that is about to come in, while the bobber is still there. */
	private ArrivingItem haul() {
		Vec3 bobber = player.fishing.position();
		List<ItemEntity> others = ArrivingItem.around(player, bobber);
		return new ArrivingItem(player, bobber, item -> !others.contains(item), ArrivingItem.inventory(player));
	}

	private void press() {
		key().wayfarer$useInHand();
		pressing = true;
	}

	/** Waits until it is known what came with the line, and goes on with the next cast. */
	private ToolResult follow() {
		if (strayed != null) return catches.addTo(strayed);
		if (!haul.over()) return null;
		haul.tell(catches.items());
		haul = null;
		in = false;
		cast = new CastProgress();
		// The world can have changed since the last cast.
		look = null;
		return prepare();
	}

	private Line line() {
		FishingHook bobber = player.fishing;
		if (bobber == null) return Line.NONE;
		if (bobber.getHookedIn() != null) return Line.HOOKED;
		if (((FishingHookAccessor) bobber).wayfarer$biting()) return Line.BITING;
		if (floats(bobber)) return Line.FLOATING;
		return bobber.onGround() ? Line.ASHORE : Line.FLYING;
	}

	/** Vanilla: it bobs up and down around the surface, so it can be in the block above for a moment. */
	private boolean floats(FishingHook bobber) {
		BlockPos at = bobber.blockPosition();
		return player.level().getFluidState(at).is(Fluids.WATER) || player.level().getFluidState(at.below()).is(Fluids.WATER);
	}

	private ToolResult stray(FishingHook bobber) {
		if (bobber.getHookedIn() != null) {
			return FishRules.hooked(MobSight.id(bobber.getHookedIn().getType()), BlockSurroundings.text(bobber.getHookedIn().blockPosition()));
		}
		return FishRules.ashore(BlockSurroundings.id(bobber.getBlockStateOn()), BlockSurroundings.text(bobber.blockPosition()));
	}

	private ToolResult notCaught(String reason) {
		return catches.addTo(ToolResult.error(ErrorCode.NOT_CAUGHT, reason));
	}

	/** The line stays out, because nothing more is to be done now. Cost: a fish that bites then gets away. */
	@Override
	public ToolResult interrupted(Interruption why) {
		if (haul != null) haul.tellNow(catches.items());
		return catches.addTo(why.reply(doing(), ErrorCode.NOT_CAUGHT));
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}
}
