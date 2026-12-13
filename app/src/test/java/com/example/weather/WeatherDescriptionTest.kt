package com.example.weather

import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.Retrofit.formatDateAndDayOfWeek
import com.example.weather.Retrofit.getDayOfWeek
import com.example.weather.Retrofit.weatherDescription
import com.example.weather.Retrofit.weatherIconResId
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherDescriptionTest {
    @Test
    fun mapsOpenMeteoCodesToReadableConditions() {
        assertEquals("Clear sky", weatherDescription(0))
        assertEquals("Mainly clear", weatherDescription(1))
        assertEquals("Partly cloudy", weatherDescription(2))
        assertEquals("Overcast", weatherDescription(3))
        assertEquals("Fog", weatherDescription(45))
        assertEquals("Drizzle", weatherDescription(51))
        assertEquals("Rain", weatherDescription(63))
        assertEquals("Snow", weatherDescription(71))
        assertEquals("Rain showers", weatherDescription(80))
        assertEquals("Thunderstorm", weatherDescription(95))
        assertEquals("Thunderstorm with hail", weatherDescription(99))
        assertEquals("Weather unavailable", weatherDescription(-1))
    }

    @Test
    fun mapsWeatherCodesToCorrectIconDrawables() {
        assertEquals(R.drawable.ic_weather_sunny, weatherIconResId(0))
        assertEquals(R.drawable.ic_weather_partly_cloudy, weatherIconResId(1))
        assertEquals(R.drawable.ic_weather_partly_cloudy, weatherIconResId(2))
        assertEquals(R.drawable.ic_weather_cloudy, weatherIconResId(3))
        assertEquals(R.drawable.ic_weather_fog, weatherIconResId(45))
        assertEquals(R.drawable.ic_weather_drizzle, weatherIconResId(51))
        assertEquals(R.drawable.ic_weather_rain, weatherIconResId(61))
        assertEquals(R.drawable.ic_weather_snow, weatherIconResId(71))
        assertEquals(R.drawable.ic_weather_thunderstorm, weatherIconResId(95))
        assertEquals(R.drawable.ic_weather_unknown, weatherIconResId(999))
    }

    @Test
    fun formatsDateAndDayOfWeekCorrectly() {
        // 2025-02-14 is a Friday
        assertEquals("Fri, Feb 14", formatDateAndDayOfWeek("2025-02-14"))
        assertEquals("Friday", getDayOfWeek("2025-02-14"))

        // 2025-02-15 is a Saturday
        assertEquals("Sat, Feb 15", formatDateAndDayOfWeek("2025-02-15"))
        assertEquals("Saturday", getDayOfWeek("2025-02-15"))

        // Invalid date string should return original input or empty string
        assertEquals("invalid-date", formatDateAndDayOfWeek("invalid-date"))
        assertEquals("", getDayOfWeek("invalid-date"))
    }

    @Test
    fun dailyForecastItemExposesHelperProperties() {
        val item = DailyForecastItem(
            date = "2025-02-14",
            highTemperature = 22.5,
            lowTemperature = 14.0,
            weatherCode = 0
        )

        assertEquals("Friday", item.dayOfWeek)
        assertEquals("Fri, Feb 14", item.formattedDate)
        assertEquals("Clear sky", item.weatherDescriptionText)
        assertEquals(R.drawable.ic_weather_sunny, item.iconResId)
    }
}
