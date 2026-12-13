package com.example.weather.domain.model

import com.example.weather.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CityModel(
    val city: String,
    val date: String,
    val temp: String,
    val icon: String
)

data class GeoPointLocation(
    val name: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    val displayName: String
        get() = listOfNotNull(name, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class DailyForecastItem(
    val date: String,
    val highTemperature: Double,
    val lowTemperature: Double,
    val weatherCode: Int
) {
    val dayOfWeek: String
        get() = getDayOfWeekString(date)

    val formattedDate: String
        get() = formatDateAndDayOfWeekString(date)

    val weatherDescriptionText: String
        get() = getWeatherDescription(weatherCode)

    val iconResId: Int
        get() = getWeatherIconResId(weatherCode)
}

data class CurrentWeatherCondition(
    val temperature: Double,
    val weatherCode: Int,
    val time: String?
)

sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun getWeatherDescription(code: Int): String = when (code) {
    0 -> "Clear sky"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "Weather unavailable"
}

fun getWeatherIconResId(code: Int): Int = when (code) {
    0 -> R.drawable.ic_weather_sunny
    1, 2 -> R.drawable.ic_weather_partly_cloudy
    3 -> R.drawable.ic_weather_cloudy
    45, 48 -> R.drawable.ic_weather_fog
    51, 53, 55, 56, 57 -> R.drawable.ic_weather_drizzle
    61, 63, 65, 66, 67, 80, 81, 82 -> R.drawable.ic_weather_rain
    71, 73, 75, 77, 85, 86 -> R.drawable.ic_weather_snow
    95, 96, 99 -> R.drawable.ic_weather_thunderstorm
    else -> R.drawable.ic_weather_unknown
}

fun formatDateAndDayOfWeekString(dateString: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsedDate = parser.parse(dateString) ?: return dateString
        val formatter = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        formatter.format(parsedDate)
    } catch (_: Exception) {
        dateString
    }
}

fun getDayOfWeekString(dateString: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsedDate = parser.parse(dateString) ?: return ""
        val formatter = SimpleDateFormat("EEEE", Locale.getDefault())
        formatter.format(parsedDate)
    } catch (_: Exception) {
        ""
    }
}
