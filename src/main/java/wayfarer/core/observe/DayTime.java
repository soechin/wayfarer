package wayfarer.core.observe;

import java.util.Locale;

/**
 * The parts of the day in the overworld, told apart by what monsters do under the open sky in clear weather. In rain it gets dark
 * a little earlier; that is left out, because the weather is told as well.
 *
 * <p>The light of the sky falls evenly from 15 to 4 between the ticks 11867 and 13670, and rises again between 22330 and 24133
 * (vanilla: {@code gameplay/sky_light_level} in {@code data/minecraft/timeline/day.json}). A game test compares every start with
 * what the game does.
 */
public enum DayTime {
	/** Vanilla: zombies, skeletons and the like burn from here on ({@code gameplay/monsters_burn} in the same file). */
	DAY(23460),
	/**
	 * Derived: the light has fallen to 11, which is dark enough to sleep ({@code Level.isDarkOutside}).
	 * 11867 + 1803 * 4 / 11 = 12522.6.
	 */
	DUSK(12523),
	/**
	 * Derived: the light has fallen to 7, at which monsters can appear ({@code monster_spawn_light_level} in
	 * {@code data/minecraft/dimension_type/overworld.json}). 11867 + 1803 * 8 / 11 = 13178.3.
	 */
	NIGHT(13179),
	/** Derived: the light has risen above 7 again, but nothing burns yet. 22330 + 1803 * 3 / 11 = 22821.7. */
	DAWN(22822);

	/** Vanilla: {@code period_ticks} in the same file. */
	private static final int TICKS_PER_DAY = 24000;

	private final int start;

	DayTime(int start) {
		this.start = start;
	}

	/** The first tick of the day that belongs to it. */
	public int start() {
		return start;
	}

	/** @param clock the ticks of the overworld clock, which goes on counting after the first day */
	public static DayTime at(long clock) {
		long tick = clock % TICKS_PER_DAY;
		if (tick < DUSK.start) return DAY;
		if (tick < NIGHT.start) return DUSK;
		if (tick < DAWN.start) return NIGHT;
		return tick < DAY.start ? DAWN : DAY;
	}

	/** How many days of the overworld clock are over. */
	public static long daysOver(long clock) {
		return clock / TICKS_PER_DAY;
	}

	/** As it is written in replies. */
	@Override
	public String toString() {
		return name().toLowerCase(Locale.ROOT);
	}
}
