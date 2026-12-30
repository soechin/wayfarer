package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.attacking.Bow.Mark;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.client.world.Obstacle;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.ShotProgress.Sign;
import wayfarer.core.shooting.ShotRules;
import wayfarer.core.shooting.ShotRules.Crystal;

import java.util.List;

/** An end crystal, which explodes when an arrow hits it. */
record TargetCrystal(LocalPlayer player, EndCrystal crystal) implements Target {
	/** Vanilla: how far away the server tells of one ({@code EntityTypes.END_CRYSTAL} with 16 chunks). */
	private static final double KNOWN = 16 * 16;

	/** All that the client knows of. */
	static List<EndCrystal> around(LocalPlayer player) {
		return player.level().getEntitiesOfClass(EndCrystal.class, player.getBoundingBox().inflate(KNOWN), Entity::isAlive);
	}

	@Override
	public String name() {
		return Obstacle.name(crystal);
	}

	@Override
	public Phrase title() {
		return Names.of(crystal.getType());
	}

	@Override
	public ToolResult refusal() {
		return crystal.isAlive() ? seen().refusal() : ShotRules.gone(name());
	}

	/** Why the player must not let it explode by hand either, or null. */
	ToolResult spared() {
		return crystal.isAlive() ? seen().spared("attack") : ShotRules.gone(name());
	}

	/** Vanilla: one that a player has put somewhere stands on nothing, unlike those on the pillars in the end ({@code EndCrystalItem.useOn}). */
	private Crystal seen() {
		return new Crystal(BlockSurroundings.text(crystal.blockPosition()), crystal.distanceTo(player), !crystal.showsBottom(), beside());
	}

	/** Another player, or a mob that attack spares, too, so near that the explosion would hurt it, or null. */
	private String beside() {
		return player.level().getEntitiesOfClass(LivingEntity.class, crystal.getBoundingBox().inflate(ShotRules.BLAST), one -> one != player
			&& one.distanceTo(crystal) <= ShotRules.BLAST && (one instanceof Player || one instanceof Mob mob && !(mob instanceof EnderDragon) && MobFacts.spared(mob) != null))
			.stream().findFirst().map(Obstacle::name).orElse(null);
	}

	@Override
	public Mark mark() {
		return new Mark(crystal, crystal.getBoundingBox(), Vec3.ZERO, path -> refusal() == null && path.met().contains(crystal)
			&& path.met().stream().allMatch(one -> one == crystal || MobFacts.mayBeShot(player, one, null)));
	}

	@Override
	public void shot() {
		// One that is gone does not come back.
	}

	@Override
	public Sign sign() {
		return crystal.isAlive() ? Sign.NONE : Sign.CHANGE;
	}

	/** How many the client knows of that heal the dragon. */
	static int left(LocalPlayer player) {
		return (int) around(player).stream().filter(EndCrystal::showsBottom).count();
	}

	@Override
	public Kv hit(int shots) {
		return ShotRules.hit(MobSight.id(crystal.getType()), BlockSurroundings.text(crystal.blockPosition()), null, left(player), shots, Bow.arrows(player));
	}
}
