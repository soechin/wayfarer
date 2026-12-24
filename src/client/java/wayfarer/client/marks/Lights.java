package wayfarer.client.marks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.core.particles.ParticleTypes;
import wayfarer.core.marks.Mote;

import java.util.List;

/**
 * Lights in one color, made of vanilla particles that nobody else sees. They last only a moment and are made again and again, so they are
 * gone soon after nobody asks for them any more. Client thread only.
 */
final class Lights {
	/** Design choice: lights next to each other are renewed this many game ticks apart, so that they twinkle. */
	private static final int APART = 3;

	private final int color;
	private final int lifetime;
	private int ticks;

	/**
	 * @param color    RGB
	 * @param lifetime how many game ticks a light lasts
	 */
	Lights(int color, int lifetime) {
		this.color = color;
		this.lifetime = lifetime;
	}

	/** Begins with the lights of one more game tick. */
	void tick() {
		ticks++;
	}

	/**
	 * Keeps lights where they are.
	 *
	 * @param place the number of the first one in its row, which says when it is its turn to be renewed
	 */
	void keep(List<Mote> motes, int place) {
		// Derived: a light fades in the second half of its life (vanilla SimpleAnimatedParticle.tick), and the next one is there by then.
		int every = lifetime / 2;
		for (int i = 0; i < motes.size(); i++) {
			if ((ticks + (place + i) * APART) % every == 0) show(motes.get(i), 0);
		}
	}

	/**
	 * Makes one light. Design choice: right in the particle engine, which knows neither the distance of 32 blocks, beyond which vanilla
	 * leaves particles out ({@code ClientLevel.doAddParticle}), nor the setting for fewer particles: a walk can go farther, and half a trail
	 * shows no way. Cost: players who want fewer particles hide them with the HUD.
	 *
	 * @param rise how many blocks it goes up in its first game tick
	 */
	void show(Mote mote, double rise) {
		if (Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.END_ROD, mote.x(), mote.y(), mote.z(), 0, rise, 0)
			instanceof SimpleAnimatedParticle light) {
			light.setColor(color);
			light.setFadeColor(color);
			light.setLifetime(lifetime);
			light.scale((float) mote.size());
		}
	}
}
