package com.example.weather.domain.repository

import com.example.weather.domain.model.CityModel
import com.example.weather.domain.model.CurrentWeatherCondition
import com.example.weather.domain.model.DailyForecastItem
import com.example.weather.domain.model.GeoPointLocation

interface WeatherRepository {
    suspend fun searchCity(name: String): Result<GeoPointLocation>
    suspend fun getWeatherForecast(
        latitude: Double,
        longitude: Double,
        forecastDays: Int = 14
    ): Result<Pair<CurrentWeatherCondition?, List<DailyForecastItem>>>
    suspend fun saveCityToHistory(city: CityModel)
    suspend fun getHistoryCities(): List<CityModel>
}
