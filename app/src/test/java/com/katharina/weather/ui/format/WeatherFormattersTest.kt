package com.katharina.weather.ui.format

import com.katharina.weather.R
import com.katharina.weather.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WeatherFormattersTest {

    @Test
    fun testFormatObservationTimeToday() {
        val now = ZonedDateTime.now(ZoneId.of("Europe/Berlin"))
        val instant = now.withHour(19).withMinute(0).toInstant()
        assertEquals("19:00", formatObservationTime(instant))
        assertEquals("–", formatObservationTime(null))
    }

    @Test
    fun testFormatObservationTimeYesterday() {
        val now = ZonedDateTime.now(ZoneId.of("Europe/Berlin"))
        val yesterday = now.minusDays(1).withHour(19).withMinute(0)
        assertEquals("Yesterday 19:00", formatObservationTime(yesterday.toInstant()))
    }

    @Test
    fun testFormatDistance() {
        assertEquals("3.8", formatDistance(3767.0))
        assertEquals("0.0", formatDistance(0.0))
        assertEquals("–", formatDistance(null))
    }

    @Test
    fun testGetWeatherIconRes() {
        assertEquals(R.drawable.ic_weather_fill_clear_day, getWeatherIconRes("sunny"))
        assertEquals(R.drawable.ic_weather_fill_clear_day, getWeatherIconRes("clear-day"))
        assertEquals(R.drawable.ic_weather_fill_clear_night, getWeatherIconRes("clear-night"))
        assertEquals(R.drawable.ic_weather_fill_cloudy, getWeatherIconRes("cloudy"))
        assertEquals(R.drawable.ic_weather_fill_rain, getWeatherIconRes("rain"))
        assertEquals(R.drawable.ic_weather_fill_unknown, getWeatherIconRes("unknown-icon"))
        assertEquals(R.drawable.ic_weather_fill_unknown, getWeatherIconRes(null))
    }

    @Test
    fun testGetWeatherTintableIconRes() {
        assertEquals(R.drawable.ic_weather_clear_day, getWeatherTintableIconRes("sunny"))
        assertEquals(R.drawable.ic_weather_clear_day, getWeatherTintableIconRes("clear-day"))
        assertEquals(R.drawable.ic_weather_clear_night, getWeatherTintableIconRes("clear-night"))
        assertEquals(R.drawable.ic_weather_cloudy, getWeatherTintableIconRes("cloudy"))
        assertEquals(R.drawable.ic_weather_rain, getWeatherTintableIconRes("rain"))
        assertEquals(R.drawable.ic_weather_unknown, getWeatherTintableIconRes("unknown-icon"))
        assertEquals(R.drawable.ic_weather_unknown, getWeatherTintableIconRes(null))
    }

    @Test
    fun testEveryWeatherConditionExceptUnknownMapsToDrawableDifferentFromUnknown() {
        val unknownDrawable = getWeatherIconRes("unknown")
        assertEquals(R.drawable.ic_weather_fill_unknown, unknownDrawable)

        WeatherCondition.entries.filter { it != WeatherCondition.UNKNOWN }.forEach { condition ->
            val drawableFromName = getWeatherIconRes(condition.name)
            val drawableFromDayVariantName = getWeatherIconRes(condition.toDayVariant().name)

            assertNotEquals(
                "Condition $condition (.name=${condition.name}) mapped to ic_weather_fill_unknown",
                unknownDrawable,
                drawableFromName
            )
            assertNotEquals(
                "Condition $condition (.toDayVariant().name=${condition.toDayVariant().name}) mapped to ic_weather_fill_unknown",
                unknownDrawable,
                drawableFromDayVariantName
            )
        }
    }
}
