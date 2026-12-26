package wayfarer.client.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

import java.util.Collection;
import java.util.List;

/**
 * The mobs of some kinds around the player, seen or not, as far away as the client knows of them.
 *
 * @param radius       how far it has looked, in blocks
 * @param partlyLoaded whether there can be more, because the client does not know all of the world up to there
 * @param mobs         all that are alive
 */
public record MobSearch(int radius, boolean partlyLoaded, List<Mob> mobs) {
	/**
	 * Design choice: as far as there are monsters around a player, who go when they are farther away (vanilla {@code Mob.checkDespawn}).
	 * Cost: animals and villagers up to 32 blocks farther away are left out, although the client knows of them.
	 */
	public static final int RADIUS = MobCategory.MONSTER.getDespawnDistance();

	/**
	 * Looks for them now, on the client thread. The server tells of a mob up to the tracking range of its kind, and never beyond the view
	 * distance (vanilla {@code ChunkMap.TrackedEntity.updatePlayer}), so it looks no farther than that: what it does not find is not there.
	 */
	public static MobSearch of(Minecraft mc, LocalPlayer player, Collection<EntityType<?>> kinds) {
		int chunks = Math.min(mc.options.getEffectiveRenderDistance(), kinds.stream().mapToInt(EntityType::clientTrackingRange).min().orElseThrow());
		int radius = Math.min(RADIUS, SectionPos.sectionToBlockCoord(chunks));
		boolean partlyLoaded = BlockSearch.chunks(player.blockPosition(), radius)
			.anyMatch(chunk -> player.level().getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null);
		return new MobSearch(radius, partlyLoaded, player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
			mob -> kinds.contains(mob.getType()) && mob.isAlive() && mob.position().distanceTo(player.position()) <= radius));
	}

	/**
	 * Whether it is a kind of mob. Vanilla does not say so of a kind, only of a single one, but gives every kind of {@code Mob}, and nothing
	 * else, a range for following others ({@code Mob.createMobAttributes}).
	 *
	 * @param kind null for none
	 */
	@SuppressWarnings("unchecked")
	public static boolean isMob(EntityType<?> kind) {
		return kind != null && DefaultAttributes.hasSupplier(kind)
			&& DefaultAttributes.getSupplier((EntityType<? extends Mob>) kind).hasAttribute(Attributes.FOLLOW_RANGE);
	}
}
