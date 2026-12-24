package wayfarer.client.marks;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.marks.Beam;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Way;

/** Shows where the player is walking: a trail along the next steps and a beam at the goal. */
final class WayMarks {
	/** Design choice: how many game ticks a light lasts. Cost: the lights are still there this long after the walk has ended. */
	static final int LIFETIME = 16;
	/**
	 * Design choice: how many blocks a light of the beam rises in its first game tick. Derived: vanilla keeps 0.91 of the speed each tick
	 * ({@code SimpleAnimatedParticle}), so it rises less than half a block in its life: the beam seems to drift, not to shoot up.
	 */
	private static final double RISE = 0.05;
	/** Design choice: a pale mint, which neither grass, stone, sand nor snow has. RGB. */
	private static final int COLOR = 0xA0FFE4;

	private final Lights lights = new Lights(COLOR, LIFETIME);

	void light(Minecraft mc, Way way) {
		lights.tick();
		lights.keep(Trail.of(way), way.done() * Trail.MOTES_PER_STEP);
		Vec3 eyes = mc.player.getEyePosition();
		Beam beam = Beam.at(way.goal(), way.goal().distance(eyes.x, eyes.y, eyes.z));
		lights.keep(beam.ring(), 0);
		RandomSource random = mc.level.getRandom();
		for (int i = 0; i < beam.motes() / LIFETIME; i++) {
			lights.show(beam.mote(random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble()), RISE);
		}
	}
}
