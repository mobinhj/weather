package com.example.weather.data.repository

import com.example.weather.Database.CitiesDBHelper
import com.example.weather.Retrofit.OpenMeteoServices
import com.example.weather.domain.model.CityModel
import com.example.weather.domain.model.CurrentWeatherCondition
import com.example.weather.domain.model.DailyForecastItem
import com.example.weather.domain.model.GeoPointLocation
import com.example.weather.domain.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WeatherRepositoryImpl(
    private val dbHelper: CitiesDBHelper
) : WeatherRepository {

    override suspend fun searchCity(name: String): Result<GeoPointLocation> = withContext(Dispatchers.IO) {
        try {
            val response = OpenMeteoServices.geocoding.searchCity(name).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Geocoding failed with HTTP ${response.code()}"))
            }
            val result = response.body()?.results?.firstOrNull()
            if (result != null && result.latitude != null && result.longitude != null) {
                Result.success(
                    GeoPointLocation(
                        name = result.name ?: name,
                        country = result.country,
                        latitude = result.latitude,
                        longitude = result.longitude
                    )
                )
            } else {
                Result.failure(Exception("No matching city found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getWeatherForecast(
        latitude: Double,
        longitude: Double,
        forecastDays: Int
    ): Result<Pair<CurrentWeatherCondition?, List<DailyForecastItem>>> = withContext(Dispatchers.IO) {
        try {
            val response = OpenMeteoServices.weather.getWeather(
                latitude = latitude,
                longitude = longitude,
                forecastDays = forecastDays
            ).execute()

            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Weather service returned HTTP ${response.code()}"))
            }

            val body = response.body() ?: return@withContext Result.failure(Exception("Empty forecast response"))
            val current = body.current
            val currentCondition = if (current?.temperature != null && current.weatherCode != null) {
                CurrentWeatherCondition(
                    temperature = current.temperature,
                    weatherCode = current.weatherCode,
                    time = current.time
                )
            } else null

            val daily = body.daily
            val dates = daily?.dates.orEmpty()
            val highs = daily?.maxTemperatures.orEmpty()
            val lows = daily?.minTemperatures.orEmpty()
            val codes = daily?.weatherCodes.orEmpty()

            val forecastItems = (0 until minOf(dates.size, highs.size, lows.size, codes.size)).map { i ->
                DailyForecastItem(
                    date = dates[i],
                    highTemperature = highs[i],
                    lowTemperature = lows[i],
                    weatherCode = codes[i]
                )
            }

            Result.success(Pair(currentCondition, forecastItems))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveCityToHistory(city: CityModel) = withContext(Dispatchers.IO) {
        dbHelper.insertCity(
            com.example.weather.Database.CityModel(
                city.city,
                city.date,
                city.temp,
                city.icon
            )
        )
        Unit
    }

    override suspend fun getHistoryCities(): List<CityModel> = withContext(Dispatchers.IO) {
        val list = dbHelper.readAllCities()
        list.map {
            CityModel(
                city = it.city,
                date = it.date,
                temp = it.temp,
                icon = it.icon
            )
        }
    }
}
