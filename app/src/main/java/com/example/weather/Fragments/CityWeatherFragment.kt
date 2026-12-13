package com.example.weather.Fragments

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.weather.Database.CitiesDBHelper
import com.example.weather.Database.CityModel
import com.example.weather.MyListAdapter
import com.example.weather.R
import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.Retrofit.GeocodingResponse
import com.example.weather.Retrofit.OpenMeteoServices
import com.example.weather.Retrofit.WeatherResponse
import com.example.weather.Retrofit.weatherDescription
import com.example.weather.Retrofit.weatherIconResId
import com.example.weather.databinding.FragmentCityWeatherBinding
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CityWeatherFragment : Fragment() {
    private var _binding: FragmentCityWeatherBinding? = null
    private val binding get() = _binding!!
    private lateinit var citiesDBHelper: CitiesDBHelper

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        citiesDBHelper = CitiesDBHelper(requireContext())
        _binding = FragmentCityWeatherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerView.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        binding.cityEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                val cityName = binding.cityEditText.text.toString().trim()
                if (cityName.isBlank()) {
                    showError("Enter a city name")
                } else {
                    hideKeyboard()
                    requestCityWeather(cityName)
                }
                true
            } else {
                false
            }
        }
    }

    private fun requestCityWeather(cityName: String) {
        binding.cityEditText.text.clear()
        binding.updateAt.text = Date().toString()
        binding.address.text = ""
        binding.tempView.text = ""
        binding.latTextView.text = ""
        binding.longTextView.text = ""
        binding.imageSeason.visibility = View.GONE
        binding.recyclerView.adapter = MyListAdapter(emptyList())
        binding.errorText.visibility = View.GONE
        binding.loader.visibility = View.VISIBLE

        OpenMeteoServices.geocoding.searchCity(cityName)
            .enqueue(object : Callback<GeocodingResponse> {
                override fun onFailure(call: Call<GeocodingResponse>, t: Throwable) {
                    Log.e(TAG, "Geocoding request failed", t)
                    showError("Could not look up the city: ${t.localizedMessage ?: "network error"}")
                }

                override fun onResponse(
                    call: Call<GeocodingResponse>,
                    response: Response<GeocodingResponse>
                ) {
                    if (!response.isSuccessful) {
                        Log.e(TAG, "Geocoding request failed with HTTP ${response.code()}")
                        showError("City lookup failed (HTTP ${response.code()})")
                        return
                    }
                    val location = response.body()?.results?.firstOrNull()
                    val latitude = location?.latitude
                    val longitude = location?.longitude
                    if (location == null || latitude == null || longitude == null) {
                        showError("No matching city was found")
                        return
                    }
                    requestWeather(
                        latitude = latitude,
                        longitude = longitude,
                        displayName = listOfNotNull(location.name, location.country)
                            .joinToString(", ")
                    )
                }
            })
    }

    private fun requestWeather(latitude: Double, longitude: Double, displayName: String) {
        OpenMeteoServices.weather.getWeather(latitude, longitude)
            .enqueue(object : Callback<WeatherResponse> {
                override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                    Log.e(TAG, "Forecast request failed", t)
                    showError("Could not retrieve weather: ${t.localizedMessage ?: "network error"}")
                }

                @SuppressLint("SetTextI18n")
                override fun onResponse(
                    call: Call<WeatherResponse>,
                    response: Response<WeatherResponse>
                ) {
                    if (!response.isSuccessful) {
                        Log.e(TAG, "Forecast request failed with HTTP ${response.code()}")
                        showError("Weather service failed (HTTP ${response.code()})")
                        return
                    }
                    val weather = response.body()
                    val current = weather?.current
                    val temperature = current?.temperature
                    val code = current?.weatherCode
                    if (temperature == null || code == null) {
                        Log.e(TAG, "Forecast response did not contain current conditions")
                        showError("Weather data was unavailable for this city")
                        return
                    }

                    val currentBinding = _binding ?: return
                    currentBinding.loader.visibility = View.GONE
                    currentBinding.errorText.visibility = View.GONE
                    currentBinding.address.text =
                        "$displayName · ${weatherDescription(code)}"
                    currentBinding.tempView.text = "${temperature.toInt()}°C"
                    currentBinding.latTextView.text = "Lat: $latitude"
                    currentBinding.longTextView.text = "Long: $longitude"
                    currentBinding.updateAt.text =
                        "${current?.time ?: Date()} · ${getString(R.string.weather_attribution)}"

                    val daily = weather.daily
                    val dates = daily?.dates.orEmpty()
                    val highs = daily?.maxTemperatures.orEmpty()
                    val lows = daily?.minTemperatures.orEmpty()
                    val codes = daily?.weatherCodes.orEmpty()
                    val forecasts = (0 until minOf(dates.size, highs.size, lows.size, codes.size))
                        .map { index ->
                            DailyForecastItem(dates[index], highs[index], lows[index], codes[index])
                        }
                    currentBinding.recyclerView.apply {
                        layoutManager =
                            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
                        adapter = MyListAdapter(forecasts)
                    }
                    currentBinding.imageSeason.apply {
                        setImageResource(weatherIconResId(code))
                        contentDescription = weatherDescription(code)
                        visibility = View.VISIBLE
                    }
                    citiesDBHelper.insertCity(
                        CityModel(
                            displayName,
                            current?.time?.take(10)
                                ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                            temperature.toString(),
                            code.toString()
                        )
                    )
                }
            })
    }

    private fun showError(message: String) {
        val currentBinding = _binding ?: return
        currentBinding.loader.visibility = View.GONE
        currentBinding.errorText.visibility = View.VISIBLE
        currentBinding.errorText.text = message
        if (isAdded) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
        }
    }

    private fun hideKeyboard() {
        val focusedView = activity?.currentFocus ?: return
        (activity?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.hideSoftInputFromWindow(focusedView.windowToken, 0)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val TAG = "CityWeather"
    }
}
