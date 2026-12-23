package wayfarer.core.observe;

import java.util.Locale;

/** What the sky of the overworld tells the player. The other dimensions have neither day nor weather. */
public record Sky(DayTime time, Weather weather) {
	public enum Weather {
		CLEAR, RAIN, THUNDER;

		/** As it is written in replies. */
		@Override
		public String toString() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
