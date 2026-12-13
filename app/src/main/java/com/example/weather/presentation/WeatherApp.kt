package com.example.weather.presentation

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.weather.R
import com.example.weather.core.AppLanguage
import com.example.weather.core.AppStrings
import com.example.weather.core.WeatherTheme
import com.example.weather.features.city.CityViewModel
import com.example.weather.features.history.HistoryViewModel
import com.example.weather.features.map.MapViewModel
import com.google.android.gms.location.LocationServices
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

sealed class Destination(val route: String) {
    data object City : Destination("city")
    data object Map : Destination("map")
    data object History : Destination("history")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherApp(application: Application, initialLanguage: AppLanguage, initialDark: Boolean,
               onLanguageChanged: (AppLanguage) -> Unit, onThemeChanged: (Boolean) -> Unit) {
    var language by remember { mutableStateOf(initialLanguage) }
    var dark by remember { mutableStateOf(initialDark) }
    val strings = remember(language) { AppStrings(language) }
    val direction = if (language == AppLanguage.PERSIAN) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        WeatherTheme(darkTheme = dark) {
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val current = backStack?.destination?.route

            Scaffold(
                topBar = {
                    TopAppBar(title = { Text(when (current) {
                        Destination.Map.route -> strings.map
                        Destination.History.route -> strings.history
                        else -> strings.city
                    }) }, actions = {
                        TextButton(onClick = {
                            val next = if (language == AppLanguage.PERSIAN) AppLanguage.ENGLISH else AppLanguage.PERSIAN
                            language = next
                            onLanguageChanged(next)
                        }) { Text(if (language == AppLanguage.PERSIAN) "EN" else "فا") }
                        IconButton(onClick = { dark = !dark; onThemeChanged(dark) }) {
                            Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, strings.theme)
                        }
                    })
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(selected = current == Destination.City.route,
                            onClick = { navController.navigate(Destination.City.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                            icon = { Icon(Icons.Default.LocationCity, null) }, label = { Text(strings.city) })
                        NavigationBarItem(selected = current == Destination.Map.route,
                            onClick = { navController.navigate(Destination.Map.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                            icon = { Icon(Icons.Default.Map, null) }, label = { Text(strings.map) })
                        NavigationBarItem(selected = current == Destination.History.route,
                            onClick = { navController.navigate(Destination.History.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                            icon = { Icon(Icons.Default.History, null) }, label = { Text(strings.history) })
                    }
                }
            ) { padding ->
                NavHost(navController, startDestination = Destination.City.route,
                    modifier = Modifier.padding(padding)) {
                    composable(Destination.City.route) { CityScreen(strings, language) }
                    composable(Destination.Map.route) { MapScreen(strings) }
                    composable(Destination.History.route) { HistoryScreen(strings) }
                }
            }
        }
    }
}

@Composable
private fun CityScreen(strings: AppStrings, language: AppLanguage,
                        vm: CityViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column {
                OutlinedTextField(value = state.query,
                    onValueChange = { vm.updateQuery(it, language.code) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(strings.enterCity) }, trailingIcon = {
                        IconButton(onClick = { vm.search(language.code) }, enabled = !state.loading) {
                            Icon(Icons.Default.Search, strings.search)
                        }
                    })
                if (state.suggestions.isNotEmpty()) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            state.suggestions.forEach { location ->
                                TextButton(onClick = { vm.selectSuggestion(location, language.code) },
                                    modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(countryFlag(location.countryCode))
                                        Text(listOfNotNull(location.name, location.country).joinToString(", "))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        state.error?.let { item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(it, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { vm.retry() }) { Text("Retry") }
            }
        } }
        state.temperature?.let { temperature ->
            item {
                Card(Modifier.fillFill()) { Column(Modifier.padding(20.dp)) {
                    Text(state.name, style = MaterialTheme.typography.titleLarge)
                    Text("${temperature.toInt()}°C", style = MaterialTheme.typography.displayMedium)
                    state.weatherCode?.let { Text(strings.weatherDescription(it)) }
                } }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.forecast) { ForecastCard(it, strings) }
                }
            }
        }
    }
}

private fun Modifier.fillFill(): Modifier = this.fillMaxWidth()

@Composable
private fun ForecastCard(item: com.example.weather.Retrofit.DailyForecastItem, strings: AppStrings) {
    Card(modifier = Modifier.width(150.dp)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.formattedDate, style = MaterialTheme.typography.labelMedium)
            Image(painterResource(item.iconResId), null, Modifier.size(40.dp))
            Text(strings.weatherDescription(item.weatherCode))
            Text("${item.lowTemperature.toInt()}° / ${item.highTemperature.toInt()}°",
                style = MaterialTheme.typography.titleMedium)
            val probability = maxOf(item.precipitationProbability, item.snowfallProbability)
            if (probability > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (item.snowfallProbability >= item.precipitationProbability)
                        Icons.Default.AcUnit else Icons.Default.WaterDrop, null,
                        tint = MaterialTheme.colorScheme.primary)
                    Text(" $probability%")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapScreen(strings: AppStrings, vm: MapViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    val fused = remember(context) { LocationServices.getFusedLocationProviderClient(context) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            try {
                fused.lastLocation.addOnSuccessListener { location ->
                    location?.let { vm.selectLocation(it.latitude, it.longitude) }
                }
            } catch (_: SecurityException) { }
        }
    }

    DisposableEffect(Unit) { onDispose { vm.clearSelection() } }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { ctx ->
            Configuration.getInstance().userAgentValue = "WeatherApp/1.0"
            MapView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                isTilesScaledToDpi = true
                controller.setZoom(state.zoom)
                controller.setCenter(GeoPoint(state.latitude, state.longitude))
                overlays.add(MapEventsOverlay(ctx, object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                        vm.selectLocation(point.latitude, point.longitude)
                        return true
                    }
                    override fun longPressHelper(point: GeoPoint): Boolean {
                        vm.selectLocation(point.latitude, point.longitude)
                        return true
                    }
                }))
            }
        }, update = { mapView ->
            mapView.controller.setZoom(state.zoom)
            mapView.controller.setCenter(GeoPoint(state.latitude, state.longitude))
            mapView.overlays.removeAll { it is Marker }
            if (state.hasSelection) {
                Marker(mapView).apply {
                    position = GeoPoint(state.latitude, state.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    mapView.overlays.add(this)
                }
            }
            mapView.invalidate()
        }, modifier = Modifier.fillMaxSize(), onRelease = { mapView -> mapView.onDetach() })

        Card(Modifier.align(Alignment.TopCenter).padding(12.dp)) {
            Text(strings.mapHint, Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
        FloatingActionButton(onClick = {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
                try {
                    fused.lastLocation.addOnSuccessListener { location ->
                        location?.let { vm.selectLocation(it.latitude, it.longitude) }
                    }
                } catch (_: SecurityException) { }
            } else {
                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION))
            }
        }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Default.MyLocation, strings.map)
        }
    }

    if (state.hasSelection) {
        ModalBottomSheet(onDismissRequest = { vm.clearSelection() }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.forecast, style = MaterialTheme.typography.titleLarge)
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                state.error?.let {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(it, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { vm.retry() }) { Text("Retry") }
                    }
                }
                state.temperature?.let { Text("${it.toInt()}°C", style = MaterialTheme.typography.headlineMedium) }
                state.weatherCode?.let { Text(strings.weatherDescription(it)) }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.forecast) { ForecastCard(it, strings) }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(strings: AppStrings, vm: HistoryViewModel = viewModel()) {
    val cities by vm.cities.collectAsState()
    LaunchedEffect(Unit) { vm.refresh() }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(strings.historyCount(cities.size), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        if (cities.isEmpty()) Text(strings.noHistory)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cities) { city ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(city.city, style = MaterialTheme.typography.titleMedium)
                        Text("${city.temp}°C · ${city.date}")
                    }
                }
            }
        }
    }
}

private fun countryFlag(countryCode: String?): String {
    val code = countryCode?.uppercase()?.take(2) ?: return "🏳️"
    if (code.length != 2 || code.any { it !in 'A'..'Z' }) return "🏳️"
    val first = Character.toChars(code[0].code - 'A'.code + 0x1F1E6)
    val second = Character.toChars(code[1].code - 'A'.code + 0x1F1E6)
    return String(first) + String(second)
}
