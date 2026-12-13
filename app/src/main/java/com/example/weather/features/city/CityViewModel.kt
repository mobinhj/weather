package com.example.weather.features.city

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.weather.Database.CityModel
import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.Retrofit.GeocodingResult
import com.example.weather.data.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CityUiState(
    val query: String = "",
    val suggestions: List<GeocodingResult> = emptyList(),
    val loading: Boolean = false,
    val name: String = "",
    val temperature: Double? = null,
    val weatherCode: Int? = null,
    val forecast: List<DailyForecastItem> = emptyList(),
    val error: String? = null
)

class CityViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val _state = MutableStateFlow(CityUiState())
    val state: StateFlow<CityUiState> = _state.asStateFlow()
    private var suggestionJob: Job? = null
    private var pendingLocation: GeocodingResult? = null

    fun updateQuery(value: String, languageCode: String) {
        _state.update { it.copy(query = value, suggestions = if (value.length <= 2) emptyList() else it.suggestions) }
        suggestionJob?.cancel()
        val query = value.trim()
        if (query.length <= 2) return
        suggestionJob = viewModelScope.launch {
            delay(350)
            try {
                val suggestions = repository.searchCities(query, languageCode)
                _state.update { it.copy(suggestions = suggestions) }
            } catch (_: Throwable) {
                _state.update { it.copy(suggestions = emptyList()) }
            }
        }
    }

    fun selectSuggestion(location: GeocodingResult, languageCode: String) {
        pendingLocation = location

        val name = listOfNotNull(location.name, location.country).joinToString(", ")
        _state.update { it.copy(query = name, suggestions = emptyList()) }
        loadWeather(location, name)
    }

    fun search(languageCode: String) {
        val query = _state.value.query.trim()
        if (query.length <= 2) return
        viewModelScope.launch {
            try {
                val location = repository.searchCity(query, languageCode) ?: return@launch
                selectSuggestion(location, languageCode)
            } catch (t: Throwable) {
                _state.update { it.copy(error = t.message) }
            }
        }
    }

    private fun loadWeather(location: GeocodingResult, name: String) {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val forecast = repository.forecast(location.latitude ?: 0.0, location.longitude ?: 0.0)
                _state.update { it.copy(loading = false, name = name, temperature = forecast.temperature,
                    weatherCode = forecast.weatherCode, forecast = forecast.forecast) }
                repository.saveCity(CityModel(name, forecast.time?.take(10).orEmpty(),
                    forecast.temperature.toString(), forecast.weatherCode.toString()))
            } catch (t: Throwable) {
                _state.update { it.copy(loading = false, error = t.message) }
            }
        }
    }

    fun retry() {
        pendingLocation?.let {
            val name = listOfNotNull(it.name, it.country).joinToString(", ")
            loadWeather(it, name)
        }
    }
}
