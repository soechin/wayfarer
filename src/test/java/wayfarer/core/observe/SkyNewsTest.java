package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.Sky.Weather;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkyNewsTest {
	private final SkyNews news = new SkyNews();

	private List<String> takeAt(DayTime time, Weather weather) {
		news.see(new Sky(time, weather));
		return news.take();
	}

	@Test
	void theFirstAnswerHasNoNews() {
		assertEquals(List.of(), news.take());
		assertEquals(List.of(), takeAt(DayTime.NIGHT, Weather.RAIN));
	}

	@Test
	void aChangeIsToldOnce() {
		takeAt(DayTime.DAY, Weather.CLEAR);
		assertEquals(List.of("time_changed time=dusk"), takeAt(DayTime.DUSK, Weather.CLEAR));
		assertEquals(List.of(), takeAt(DayTime.DUSK, Weather.CLEAR));
		assertEquals(List.of("weather_changed weather=rain"), takeAt(DayTime.DUSK, Weather.RAIN));
		assertEquals(List.of(), takeAt(DayTime.DUSK, Weather.RAIN));
	}

	@Test
	void timeAndWeatherHaveALineEach() {
		takeAt(DayTime.DAY, Weather.CLEAR);
		assertEquals(List.of("time_changed time=dusk", "weather_changed weather=thunder"), takeAt(DayTime.DUSK, Weather.THUNDER));
	}

	@Test
	void onlyWhatItIsLikeNowIsTold() {
		takeAt(DayTime.DAY, Weather.CLEAR);
		news.see(new Sky(DayTime.DUSK, Weather.RAIN));
		assertEquals(List.of("time_changed time=night"), takeAt(DayTime.NIGHT, Weather.CLEAR));
	}

	@Test
	void whatChangedInAnotherDimensionIsToldOnTheWayBack() {
		takeAt(DayTime.DAY, Weather.CLEAR);
		news.see(null);
		assertEquals(List.of(), news.take());
		assertEquals(List.of("time_changed time=night"), takeAt(DayTime.NIGHT, Weather.CLEAR));
	}

	@Test
	void anotherWorldBeginsWithoutNews() {
		takeAt(DayTime.DAY, Weather.CLEAR);
		news.forget();
		assertEquals(List.of(), news.take());
		assertEquals(List.of(), takeAt(DayTime.NIGHT, Weather.RAIN));
	}
}
