package com.example.weather.features.map

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.weather.Database.CityModel
import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapUiState(
    val latitude: Double = 32.0,
    val longitude: Double = 53.0,
    val zoom: Double = 4.5,
    val loading: Boolean = false,
    val temperature: Double? = null,
    val weatherCode: Int? = null,
    val forecast: List<DailyForecastItem> = emptyList(),
    val hasSelection: Boolean = false,
    val error: String? = null
)

class MapViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    fun clearSelection() {
        _state.update { it.copy(loading = false, temperature = null, weatherCode = null,
            forecast = emptyList(), hasSelection = false, error = null) }
    }

    fun selectLocation(latitude: Double, longitude: Double) {
        _state.update { it.copy(latitude = latitude, longitude = longitude, loading = true,
            temperature = null, weatherCode = null, forecast = emptyList(),
            hasSelection = true, error = null) }
        viewModelScope.launch {
            try {
                val result = repository.forecast(latitude, longitude, 14)
                _state.update { it.copy(loading = false, temperature = result.temperature,
                    weatherCode = result.weatherCode, forecast = result.forecast) }
                repository.saveCity(CityModel("Selected map location", result.time?.take(10).orEmpty(),
                    result.temperature.toString(), result.weatherCode.toString()))
            } catch (t: Throwable) {
                _state.update { it.copy(loading = false, error = t.message) }
            }
        }
    }

    fun retry() {
        selectLocation(_state.value.latitude, _state.value.longitude)
    }
}
