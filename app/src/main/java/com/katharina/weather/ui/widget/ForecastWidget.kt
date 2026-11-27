package com.katharina.weather.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.katharina.weather.MainActivity
import com.katharina.weather.R
import com.katharina.weather.data.local.LocationDataStore
import com.katharina.weather.domain.forecast.upcoming
import com.katharina.weather.domain.model.CURRENT_LOCATION_ID
import com.katharina.weather.domain.model.HourlyForecast
import com.katharina.weather.domain.model.Place
import com.katharina.weather.domain.model.PlaceSelection
import com.katharina.weather.domain.repository.PlaceRepository
import com.katharina.weather.domain.repository.WeatherRepository
import com.katharina.weather.ui.format.getWeatherTintableIconRes
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ForecastWidgetEntryPoint {
    fun placeRepository(): PlaceRepository
    fun weatherRepository(): WeatherRepository
    fun locationDataStore(): LocationDataStore
}

class ForecastWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(context, ForecastWidgetEntryPoint::class.java)
        val placeRepo = entryPoint.placeRepository()
        val weatherRepo = entryPoint.weatherRepository()
        val locationDataStore = entryPoint.locationDataStore()

        val selection = placeRepo.selection.first()
        val place = when (selection) {
            is PlaceSelection.None -> null
            is PlaceSelection.CurrentLocation -> {
                val lastFix = locationDataStore.lastLocation.first()
                if (lastFix != null) {
                    Place(CURRENT_LOCATION_ID, lastFix.name, null, null, lastFix.latitude, lastFix.longitude, true)
                } else null
            }
            is PlaceSelection.Saved -> placeRepo.savedPlaces.first().find { it.id == selection.id }
        }

        val snapshot = place?.let { weatherRepo.observe(it).first() }
        val forecastList = snapshot?.forecast?.value ?: emptyList()
        val now = Instant.now()
        val upcomingList = forecastList.upcoming(now, 7)

        provideContent {
            WidgetContent(
                placeName = place?.name ?: "Weather",
                hours = upcomingList
            )
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
private fun WidgetContent(
    placeName: String,
    hours: List<HourlyForecast>
) {
    val textPrimary = ColorProvider(R.color.widget_text_primary)
    val textSecondary = ColorProvider(R.color.widget_text_secondary)

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .fillMaxHeight()
            .cornerRadius(16.dp)
            .background(R.color.widget_background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.Start
    ) {
        // Place Name Header (Small & Subtle)
        Text(
            text = placeName,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary
            ),
            modifier = GlanceModifier.padding(bottom = 2.dp)
        )

        // 7-Hour Forecast across Full Width
        if (hours.isEmpty()) {
            Text(
                text = "No forecast data",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = textSecondary
                )
            )
        } else {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                hours.take(7).forEachIndexed { index, hour ->
                    val timeLabel = if (index == 0) "Now" else DateTimeFormatter.ofPattern("HH:mm")
                        .withZone(ZoneId.of("Europe/Berlin"))
                        .format(hour.timestamp)
                    val tempLabel = hour.temperature?.let { "${it.toInt()}°" } ?: "–"
                    val iconRes = getWeatherTintableIconRes(hour.icon)

                    Column(
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                        verticalAlignment = Alignment.Vertical.CenterVertically,
                        modifier = GlanceModifier.defaultWeight()
                    ) {
                        Text(
                            text = timeLabel,
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = textSecondary
                            )
                        )
                        Image(
                            provider = ImageProvider(iconRes),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(textPrimary),
                            modifier = GlanceModifier.size(24.dp)
                        )
                        Text(
                            text = tempLabel,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        )
                    }
                }
            }
        }
    }
}
