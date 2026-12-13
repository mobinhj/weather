package com.example.weather.Fragments

import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.weather.Database.Adapter.DailyForecastAdapter
import com.example.weather.Database.CitiesDBHelper
import com.example.weather.Database.CityModel
import com.example.weather.R
import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.Retrofit.OpenMeteoServices
import com.example.weather.Retrofit.WeatherResponse
import com.example.weather.Retrofit.weatherDescription
import com.example.weather.Retrofit.weatherIconResId
import com.example.weather.databinding.DialogLocationForecastBinding
import com.example.weather.databinding.FragmentLocationWeatherBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class LocationWeatherFragment : Fragment() {
    private var _binding: FragmentLocationWeatherBinding? = null
    private val binding get() = _binding!!
    private lateinit var citiesDBHelper: CitiesDBHelper
    private val bgExecutor = Executors.newSingleThreadExecutor()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        citiesDBHelper = CitiesDBHelper(requireContext())
        Configuration.getInstance().userAgentValue =
            "WeatherApp/1.0 (https://github.com/mobinhj/weather)"
        _binding = FragmentLocationWeatherBinding.inflate(inflater, container, false)
        configureMap()
        return binding.root
    }

    private fun configureMap() {
        binding.mapView.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setBuiltInZoomControls(true)
            controller.setZoom(4.5)
            controller.setCenter(GeoPoint(32.0, 53.0))
            overlays.add(
                MapEventsOverlay(requireContext(), object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                        showWeatherAt(point)
                        return true
                    }

                    override fun longPressHelper(point: GeoPoint): Boolean {
                        showWeatherAt(point)
                        return true
                    }
                })
            )
        }
    }

    private fun showWeatherAt(point: GeoPoint) {
        val selectedCoordinates = getString(
            R.string.selected_coordinates,
            point.latitude,
            point.longitude
        )

        val marker = Marker(binding.mapView).apply {
            position = point
            title = selectedCoordinates
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            setOnMarkerClickListener { _, _ ->
                showWeatherAt(point)
                true
            }
        }
        binding.mapView.overlays.add(marker)
        binding.mapView.invalidate()

        showForecastBottomSheet(point, selectedCoordinates)
    }

    private fun showForecastBottomSheet(point: GeoPoint, coordinatesText: String) {
        val context = context ?: return
        val dialog = BottomSheetDialog(context)
        val dialogBinding = DialogLocationForecastBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        dialogBinding.textCoordinates.text = coordinatesText
        dialogBinding.textLocationTitle.text = coordinatesText
        dialogBinding.btnClose.setOnClickListener { dialog.dismiss() }

        dialogBinding.forecastLoader.visibility = View.VISIBLE
        dialogBinding.textForecastError.visibility = View.GONE
        dialogBinding.forecastContent.visibility = View.GONE

        fetchLocationName(point) { locationName ->
            activity?.runOnUiThread {
                if (dialog.isShowing) {
                    dialogBinding.textLocationTitle.text = locationName ?: coordinatesText
                }
            }
        }

        OpenMeteoServices.weather.getWeather(
            latitude = point.latitude,
            longitude = point.longitude,
            forecastDays = 14
        ).enqueue(object : Callback<WeatherResponse> {
            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                Log.e(TAG, "Weather forecast request failed for map coordinates", t)
                if (dialog.isShowing) {
                    dialogBinding.forecastLoader.visibility = View.GONE
                    dialogBinding.textForecastError.visibility = View.VISIBLE
                    dialogBinding.textForecastError.text =
                        getString(R.string.forecast_failed, t.localizedMessage ?: "Network error")
                }
            }

            override fun onResponse(
                call: Call<WeatherResponse>,
                response: Response<WeatherResponse>
            ) {
                if (!dialog.isShowing) return

                if (!response.isSuccessful) {
                    Log.e(TAG, "Weather forecast failed with HTTP ${response.code()}")
                    dialogBinding.forecastLoader.visibility = View.GONE
                    dialogBinding.textForecastError.visibility = View.VISIBLE
                    dialogBinding.textForecastError.text =
                        "Weather service returned HTTP ${response.code()}"
                    return
                }

                val weatherResponse = response.body()
                val current = weatherResponse?.current
                val temperature = current?.temperature
                val code = current?.weatherCode

                if (temperature == null || code == null) {
                    dialogBinding.forecastLoader.visibility = View.GONE
                    dialogBinding.textForecastError.visibility = View.VISIBLE
                    dialogBinding.textForecastError.text =
                        "Weather forecast unavailable for this location"
                    return
                }

                dialogBinding.forecastLoader.visibility = View.GONE
                dialogBinding.forecastContent.visibility = View.VISIBLE

                dialogBinding.textCurrentTemp.text = "${temperature.toInt()}°C"
                dialogBinding.imageCurrentIcon.setImageResource(weatherIconResId(code))
                dialogBinding.textCurrentCondition.text = weatherDescription(code)

                val daily = weatherResponse.daily
                val dates = daily?.dates.orEmpty()
                val highs = daily?.maxTemperatures.orEmpty()
                val lows = daily?.minTemperatures.orEmpty()
                val codes = daily?.weatherCodes.orEmpty()

                val forecastItems = (0 until minOf(dates.size, highs.size, lows.size, codes.size))
                    .map { index ->
                        DailyForecastItem(dates[index], highs[index], lows[index], codes[index])
                    }

                dialogBinding.recyclerViewForecast.apply {
                    layoutManager = LinearLayoutManager(context)
                    adapter = DailyForecastAdapter(forecastItems)
                }

                val title = dialogBinding.textLocationTitle.text.toString()
                citiesDBHelper.insertCity(
                    CityModel(
                        title,
                        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                        temperature.toString(),
                        code.toString()
                    )
                )
            }
        })

        dialog.show()
    }

    private fun fetchLocationName(point: GeoPoint, callback: (String?) -> Unit) {
        val ctx = context ?: run {
            callback(null)
            return
        }
        bgExecutor.execute {
            try {
                val geocoder = Geocoder(ctx, Locale.getDefault())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    geocoder.getFromLocation(point.latitude, point.longitude, 1) { addresses ->
                        val address = addresses.firstOrNull()
                        val name = address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: address?.countryName
                        callback(name)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(point.latitude, point.longitude, 1)
                    val address = addresses?.firstOrNull()
                    val name = address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: address?.countryName
                    callback(name)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Geocoder failed for point", e)
                callback(null)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        _binding?.mapView?.onResume()
    }

    override fun onPause() {
        _binding?.mapView?.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        bgExecutor.shutdown()
        binding.mapView.onDetach()
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val TAG = "LocationWeather"
    }
}
