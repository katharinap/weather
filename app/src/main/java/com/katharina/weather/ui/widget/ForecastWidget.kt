package com.katharina.weather.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.katharina.weather.MainActivity
import com.katharina.weather.R
import com.katharina.weather.data.local.LocationDataStore
import com.katharina.weather.domain.forecast.upcoming
import com.katharina.weather.domain.model.CURRENT_LOCATION_ID
import com.katharina.weather.domain.model.HourlyForecast
import com.katharina.weather.domain.model.Place
import com.katharina.weather.domain.model.PlaceSelection
import com.katharina.weather.domain.model.WeatherAlert
import com.katharina.weather.domain.model.visibleAt
import com.katharina.weather.domain.repository.PlaceRepository
import com.katharina.weather.domain.repository.WeatherRepository
import com.katharina.weather.ui.format.getAlertIconRes
import com.katharina.weather.ui.format.getWeatherTintableIconRes
import com.katharina.weather.ui.util.getColor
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
        val fetchedAt = snapshot?.forecast?.fetchedAt ?: snapshot?.current?.fetchedAt

        val updatedTimeStr = fetchedAt?.let {
            DateTimeFormatter.ofPattern("HH:mm")
                .withZone(ZoneId.of("Europe/Berlin"))
                .format(it)
        }

        val now = Instant.now()
        val upcomingList = forecastList.upcoming(now, 7)
        val activeAlerts = snapshot?.alerts?.value?.alerts?.visibleAt(now)?.active ?: emptyList()

        provideContent {
            GlanceTheme {
                WidgetContent(
                    placeName = place?.name ?: "Weather",
                    updatedTimeStr = updatedTimeStr,
                    activeAlerts = activeAlerts,
                    hours = upcomingList
                )
            }
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
private fun WidgetContent(
    placeName: String,
    updatedTimeStr: String?,
    activeAlerts: List<WeatherAlert>,
    hours: List<HourlyForecast>
) {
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
        // Header Row: Place Name + Alert Icon (left), Updated Timestamp (right)
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 2.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            if (activeAlerts.isNotEmpty()) {
                val topAlert = activeAlerts.first()
                val alertColorProvider = ColorProvider(
                    day = topAlert.severity.getColor(isDark = false),
                    night = topAlert.severity.getColor(isDark = true)
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Image(
                    provider = ImageProvider(topAlert.getAlertIconRes()),
                    contentDescription = "Active warning",
                    colorFilter = ColorFilter.tint(alertColorProvider),
                    modifier = GlanceModifier.size(19.dp)
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
            }

            Text(
                text = placeName,
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = GlanceTheme.colors.onSurfaceVariant
                )
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            if (updatedTimeStr != null) {
                Text(
                    text = updatedTimeStr,
                    style = TextStyle(
                        fontSize = 10.sp,
                        color = GlanceTheme.colors.onSurfaceVariant
                    )
                )
            }
        }

        // 7-Hour Forecast across Full Width
        if (hours.isEmpty()) {
            Text(
                text = "No forecast data",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = GlanceTheme.colors.onSurfaceVariant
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
                    val iconRes = getWeatherTintableIconRes(hour.condition.name)

                    Column(
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                        verticalAlignment = Alignment.Vertical.CenterVertically,
                        modifier = GlanceModifier.defaultWeight()
                    ) {
                        Text(
                            text = timeLabel,
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = GlanceTheme.colors.onSurfaceVariant
                            )
                        )
                        Image(
                            provider = ImageProvider(iconRes),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface),
                            modifier = GlanceModifier.size(24.dp)
                        )
                        Text(
                            text = tempLabel,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onSurface
                            )
                        )
                    }
                }
            }
        }
    }
}
