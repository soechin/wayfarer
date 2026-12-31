package wayfarer.client.escaping;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Aside;
import wayfarer.client.control.Hand;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.Carried;
import wayfarer.core.escaping.Splash;
import wayfarer.core.nav.Fall;

import java.util.List;

/**
 * Lets a player who falls so far that it hurts pour a bucket of water where they come down, and take it back, whatever they were doing. It works over a
 * slow connection as well: the server hears of the click before it hears that they have come down. Client thread only.
 */
public final class Falling implements Aside {
	/**
	 * Design choice: how many ticks before they come down they get ready, which is enough to have the bucket in hand and to sneak. Cost: until then they
	 * go on with what they were doing in the air.
	 */
	private static final int AHEAD = 20;
	/** Vanilla: what is left of the speed in the air after a tick ({@code LivingEntity.travelInAir}). */
	private static final double DRAG = 0.98;
	private static final double SIDEWAYS_DRAG = 0.91;
	/** Vanilla: how high a source of water is ({@code FlowingFluid.getOwnHeight}). */
	private static final double WATER = 8 / 9.0;
	/** Design choice: so far from the edge of what they land on they look at it, so that rounding does not make them miss it. */
	private static final double RIM = 0.05;

	/** Where to click, and where the water comes then. */
	private record Pour(Vec3 aim, BlockPos to) {
	}

	private final Splash splash = new Splash();
	/** Where they have poured it, or null. The server can refuse to give it back, such as when it has just moved the player, and it is there again then. */
	private BlockPos water;
	/** The number of the last click, see {@link BlockChanges}. */
	private int clicked;

	@Override
	public Taken takes(LocalPlayer player, Action during) {
		boolean poured = water != null && player.level().getFluidState(water).isSourceOfType(Fluids.WATER);
		AABB end = poured || !falls(player) ? null : end(player);
		boolean hurts = end != null && Fall.hurts(player.fallDistance + player.getY() - end.minY, player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE));
		Pour pour = hurts ? pour(player, end) : null;
		Splash.Move move = splash.next(hurts, pour != null, poured, player.isInWater() || player.onGround());
		switch (move) {
			case NOTHING -> {
				if (((BlockChanges) player.level()).wayfarer$acknowledged() >= clicked) water = null;
			}
			case GET_READY -> hold(player, Items.WATER_BUCKET);
			case POUR -> {
				water = pour.to();
				click(player, Items.WATER_BUCKET, pour.aim());
			}
			case FALL -> hold(player, Items.BUCKET);
			case TAKE_BACK -> click(player, Items.BUCKET, over(player, new AABB(water), water.getY()));
		}
		return move == Splash.Move.NOTHING ? Taken.NO : Taken.SNEAKING;
	}

	/**
	 * Whether they fall freely, it can hurt them, and they have the water for it. Vanilla: what they climb slows them down, and a fall begins anew below it
	 * ({@code LivingEntity.handleOnClimbable}).
	 */
	private static boolean falls(LocalPlayer player) {
		return !player.onGround() && player.getDeltaMovement().y < 0 && !player.onClimbable() && !player.isInWater() && !player.isInLava() && !player.isPassenger()
			&& !player.isFallFlying() && !player.getAbilities().flying && !player.getAbilities().invulnerable && !player.hasEffect(MobEffects.SLOW_FALLING)
			&& player.mayBuild() && Carried.slot(player, stack -> stack.is(Items.WATER_BUCKET)) >= 0
			&& !player.level().environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, player.blockPosition());
	}

	/** Where their body is when they come down and press nothing, or null when that is not soon, or is in water or lava. */
	private static AABB end(LocalPlayer player) {
		LevelReader level = player.level();
		AABB body = player.getBoundingBox();
		Vec3 speed = player.getDeltaMovement();
		for (int t = 0; t < AHEAD; t++) {
			Vec3 goes = Entity.collideBoundingBox(player, speed, body, player.level(), List.of());
			// Vanilla: they go down first and sideways after that, so they can land on what they are not above any more at the end of the tick
			// (Entity.collide).
			AABB down = body.move(0, goes.y, 0);
			body = body.move(goes);
			if (level.containsAnyLiquid(body)) return null;
			if (goes.y > speed.y) return down;
			speed = new Vec3(goes.x * SIDEWAYS_DRAG, (speed.y - player.getGravity()) * DRAG, goes.z * SIDEWAYS_DRAG);
		}
		return null;
	}

	/** How to pour the water so that a body that comes down there falls into it, or null when that is not possible yet, or not at all. */
	private static Pour pour(LocalPlayer player, AABB end) {
		// Vanilla: the server looks for the place by itself, from the eyes of the player as it knows them (Item.getPlayerPOVHitResult).
		// By now the keys are those of what the player was doing before, so this asks whether they sneaked in the last tick.
		if (!player.isCrouching()) return null;
		Vec3 eye = player.position().add(0, player.getEyeHeight(SneakInput.lowered(player) ? Pose.CROUCHING : Pose.STANDING), 0);
		LevelReader level = player.level();
		BlockPos ground = level.findSupportingBlock(player, new AABB(end.minX, end.minY - RIM, end.minZ, end.maxX, end.minY, end.maxZ)).orElse(null);
		if (ground == null) return null;
		// Such as the post of a fence, which is narrower than a block.
		Vec3 aim = over(player, level.getBlockState(ground).getCollisionShape(level, ground).bounds().move(ground), end.minY);
		Vec3 far = eye.add(aim.subtract(eye).normalize().scale(player.blockInteractionRange()));
		BlockHitResult hit = level.clip(new ClipContext(eye, far, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		BlockPos to = hit.getBlockPos().relative(hit.getDirection());
		if (hit.getType() == HitResult.Type.MISS || !end.intersects(new AABB(to).setMaxY(to.getY() + WATER))) return null;
		BlockState there = level.getBlockState(to);
		return there.isAir() || there.canBeReplaced(Fluids.WATER) ? new Pour(aim, to) : null;
	}

	/** The point at that height over what is there which is the nearest to straight below the player. */
	private static Vec3 over(LocalPlayer player, AABB there, double y) {
		AABB inside = there.deflate(RIM, 0, RIM);
		return new Vec3(Math.clamp(player.getX(), inside.minX, inside.maxX), y, Math.clamp(player.getZ(), inside.minZ, inside.maxZ));
	}

	private void click(LocalPlayer player, Item bucket, Vec3 aim) {
		if (!hold(player, bucket)) return;
		clicked = ((BlockChanges) player.level()).wayfarer$lastSent() + 1;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
		key().wayfarer$useInHand();
	}

	private static boolean hold(LocalPlayer player, Item bucket) {
		if (player.isUsingItem()) key().wayfarer$letGo();
		int slot = Carried.slot(player, stack -> stack.is(bucket));
		return slot >= 0 && Hand.hold(player, slot);
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}
}
