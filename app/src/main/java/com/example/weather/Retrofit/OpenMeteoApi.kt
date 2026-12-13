package com.example.weather.Retrofit

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

data class GeocodingResponse(
    @SerializedName("results") val results: List<GeocodingResult>?
)

data class GeocodingResult(
    @SerializedName("name") val name: String?,
    @SerializedName("country") val country: String?,
    @SerializedName("country_code") val countryCode: String?,
    @SerializedName("latitude") val latitude: Double?,
    @SerializedName("longitude") val longitude: Double?
)

data class WeatherResponse(
    @SerializedName("current") val current: CurrentWeather?,
    @SerializedName("daily") val daily: DailyWeather?
)

data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("weather_code") val weatherCode: Int?,
    @SerializedName("time") val time: String?
)

data class DailyWeather(
    @SerializedName("time") val dates: List<String>?,
    @SerializedName("weather_code") val weatherCodes: List<Int>?,
    @SerializedName("temperature_2m_max") val maxTemperatures: List<Double>?,
    @SerializedName("temperature_2m_min") val minTemperatures: List<Double>?,
    @SerializedName("precipitation_probability_max") val precipitationProbabilities: List<Int>?
)

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): Call<GeocodingResponse>
}

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    fun getWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,weather_code",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 14
    ): Call<WeatherResponse>
}

object OpenMeteoServices {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val geocoding: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(httpClient)
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    val weather: OpenMeteoWeatherApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(httpClient)
        .build()
        .create(OpenMeteoWeatherApi::class.java)
}

data class DailyForecastItem(
    val date: String,
    val highTemperature: Double,
    val lowTemperature: Double,
    val weatherCode: Int,
    val precipitationProbability: Int = 0,
    val snowfallProbability: Int = 0
) {
    val dayOfWeek: String
        get() = getDayOfWeek(date)

    val formattedDate: String
        get() = formatDateAndDayOfWeek(date)

    val weatherDescriptionText: String
        get() = weatherDescription(weatherCode)

    val iconResId: Int
        get() = weatherIconResId(weatherCode)
}

fun weatherDescription(code: Int): String = when (code) {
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

fun weatherIconResId(code: Int): Int = when (code) {
    0 -> com.example.weather.R.drawable.ic_weather_sunny
    1, 2 -> com.example.weather.R.drawable.ic_weather_partly_cloudy
    3 -> com.example.weather.R.drawable.ic_weather_cloudy
    45, 48 -> com.example.weather.R.drawable.ic_weather_fog
    51, 53, 55, 56, 57 -> com.example.weather.R.drawable.ic_weather_drizzle
    61, 63, 65, 66, 67, 80, 81, 82 -> com.example.weather.R.drawable.ic_weather_rain
    71, 73, 75, 77, 85, 86 -> com.example.weather.R.drawable.ic_weather_snow
    95, 96, 99 -> com.example.weather.R.drawable.ic_weather_thunderstorm
    else -> com.example.weather.R.drawable.ic_weather_unknown
}

fun formatDateAndDayOfWeek(dateString: String): String {
    return try {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val parsedDate = parser.parse(dateString) ?: return dateString
        val formatter = java.text.SimpleDateFormat("EEE, MMM d", java.util.Locale.US)
        formatter.format(parsedDate)
    } catch (_: Exception) {
        dateString
    }
}

fun getDayOfWeek(dateString: String): String {
    return try {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val parsedDate = parser.parse(dateString) ?: return ""
        val formatter = java.text.SimpleDateFormat("EEEE", java.util.Locale.US)
        formatter.format(parsedDate)
    } catch (_: Exception) {
        ""
    }
}
