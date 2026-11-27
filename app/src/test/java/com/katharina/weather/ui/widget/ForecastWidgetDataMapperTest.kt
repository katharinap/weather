package com.katharina.weather.ui.widget

import com.katharina.weather.domain.forecast.upcoming
import com.katharina.weather.domain.model.HourlyForecast
import com.katharina.weather.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ForecastWidgetDataMapperTest {

    private val now = Instant.parse("2026-11-02T14:00:00Z")

    @Test
    fun testUpcomingSevenHoursExtracted() {
        val hours = (0..10).map { h ->
            HourlyForecast(
                timestamp = now.plusSeconds(h * 3600L),
                temperature = 10.0 + h,
                condition = WeatherCondition.SUNNY,
                icon = "sunny",
                precipitation = 0.0,
                precipitationProbability = 0,
                windSpeed = 5.0,
                windGustSpeed = 10.0,
                windDirection = 90,
                cloudCover = 0,
                sunshine = 0.0,
                relativeHumidity = 50
            )
        }

        val upcomingList = hours.upcoming(now, 7)

        assertEquals(7, upcomingList.size)
        assertEquals(10.0, upcomingList[0].temperature!!, 0.1)
        assertEquals(16.0, upcomingList[6].temperature!!, 0.1)
    }

    @Test
    fun testWidgetTimeLabelFormatting() {
        val hours = (0..6).map { h ->
            HourlyForecast(
                timestamp = now.plusSeconds(h * 3600L),
                temperature = 15.0,
                condition = WeatherCondition.SUNNY,
                icon = "sunny",
                precipitation = 0.0,
                precipitationProbability = 0,
                windSpeed = 5.0,
                windGustSpeed = 10.0,
                windDirection = 90,
                cloudCover = 0,
                sunshine = 0.0,
                relativeHumidity = 50
            )
        }

        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Europe/Berlin"))

        val labels = hours.mapIndexed { index, hour ->
            if (index == 0) "Now" else timeFormatter.format(hour.timestamp)
        }

        assertEquals("Now", labels[0])
        assertEquals("16:00", labels[1]) // 14:00 UTC + 1h = 15:00 UTC = 16:00 Berlin
        assertEquals("17:00", labels[2])
        assertEquals("18:00", labels[3])
        assertEquals("19:00", labels[4])
        assertEquals("20:00", labels[5])
        assertEquals("21:00", labels[6])
    }

    @Test
    fun testNullTemperatureHandling() {
        val hourWithNullTemp = HourlyForecast(
            timestamp = now,
            temperature = null,
            condition = WeatherCondition.UNKNOWN,
            icon = "unknown",
            precipitation = null,
            precipitationProbability = null,
            windSpeed = null,
            windGustSpeed = null,
            windDirection = null,
            cloudCover = null,
            sunshine = null,
            relativeHumidity = null
        )

        val tempLabel = hourWithNullTemp.temperature?.let { "${it.toInt()}°" } ?: "–"
        assertEquals("–", tempLabel)
    }

    @Test
    fun testEmptyForecastHandling() {
        val emptyList = emptyList<HourlyForecast>().upcoming(now, 7)
        assertTrue(emptyList.isEmpty())
    }
}
