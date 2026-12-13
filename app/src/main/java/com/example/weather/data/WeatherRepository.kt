package com.example.weather.data

import android.content.Context
import com.example.weather.Database.CitiesDBHelper
import com.example.weather.Database.CityModel
import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.Retrofit.GeocodingResult
import com.example.weather.Retrofit.OpenMeteoServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

sealed class WeatherException(message: String) : Exception(message) {
    class Network(message: String = "Unable to connect. Check your internet connection.") : WeatherException(message)
    class Timeout(message: String = "The weather service timed out. Please retry.") : WeatherException(message)
    class Api(message: String) : WeatherException(message)
    class InvalidLocation(message: String = "Select a valid location.") : WeatherException(message)
}

class WeatherRepository(context: Context) {
    private val db = CitiesDBHelper(context.applicationContext)

    suspend fun searchCities(name: String, language: String): List<GeocodingResult> =
        withContext(Dispatchers.IO) {
            if (name.trim().length < 3) return@withContext emptyList()
            try {
                val response = OpenMeteoServices.geocoding
                    .searchCity(name.trim(), count = 10, language = language)
                    .execute()
                if (!response.isSuccessful) throw mapHttpError(response.code(), response.message())
                response.body()?.results.orEmpty()
            } catch (exception: WeatherException) {
                throw exception
            } catch (_: SocketTimeoutException) {
                throw WeatherException.Timeout()
            } catch (_: IOException) {
                throw WeatherException.Network()
            }
        }

    suspend fun searchCity(name: String, language: String): GeocodingResult? =
        searchCities(name, language).firstOrNull()

    suspend fun forecast(latitude: Double, longitude: Double, days: Int = 14): ForecastData =
        withContext(Dispatchers.IO) {
            if (!latitude.isFinite() || !longitude.isFinite() ||
                latitude !in -90.0..90.0 || longitude !in -180.0..180.0
            ) throw WeatherException.InvalidLocation()

            var lastError: Throwable? = null
            repeat(2) { attempt ->
                try {
                    val response = OpenMeteoServices.weather
                        .getWeather(latitude, longitude, forecastDays = days)
                        .execute()
                    if (!response.isSuccessful) throw mapHttpError(response.code(), response.message())

                    val weather = response.body()
                        ?: throw WeatherException.Api("Weather data was not included in the service response.")
                    val current = weather.current
                        ?: throw WeatherException.Api("Current weather is unavailable for this location.")
                    val daily = weather.daily
                    val dates = daily?.dates.orEmpty()
                    val highs = daily?.maxTemperatures.orEmpty()
                    val lows = daily?.minTemperatures.orEmpty()
                    val codes = daily?.weatherCodes.orEmpty()
                    val rain = daily?.precipitationProbabilities.orEmpty()
                    val size = minOf(dates.size, highs.size, lows.size, codes.size)
                    val items = (0 until size).map { index ->
                        val code = codes[index]
                        val probability = rain.getOrElse(index) { 0 }
                        val isSnow = code in setOf(71, 73, 75, 77, 85, 86)
                        DailyForecastItem(
                            date = dates[index],
                            highTemperature = highs[index],
                            lowTemperature = lows[index],
                            weatherCode = code,
                            precipitationProbability = if (isSnow) 0 else probability,
                            snowfallProbability = if (isSnow) probability else 0
                        )
                    }
                    return@withContext ForecastData(current.temperature, current.weatherCode, current.time, items)
                } catch (exception: WeatherException) {
                    lastError = exception
                    if (exception is WeatherException.InvalidLocation) throw exception
                } catch (_: SocketTimeoutException) {
                    lastError = WeatherException.Timeout()
                } catch (_: IOException) {
                    lastError = WeatherException.Network()
                }
                if (attempt == 0) delay(500)
            }
            throw lastError ?: WeatherException.Api("Weather service is temporarily unavailable.")
        }

    fun saveCity(city: CityModel) = db.insertCity(city)

    fun history(): List<CityModel> =
        db.readAllCities().sortedByDescending { it.date }.distinctBy { it.city }

    private fun mapHttpError(code: Int, message: String): WeatherException = when (code) {
        429 -> WeatherException.Api("The weather service is busy. Please retry in a moment.")
        in 500..599 -> WeatherException.Api("The weather service is temporarily unavailable.")
        400 -> WeatherException.Api("The location could not be processed by the weather service.")
        401, 403 -> WeatherException.Api("Weather service access was rejected.")
        else -> WeatherException.Api("Weather request failed (HTTP $code${if (message.isBlank()) "" else " - $message"}).")
    }
}

data class ForecastData(
    val temperature: Double?,
    val weatherCode: Int?,
    val time: String?,
    val forecast: List<DailyForecastItem>
)

