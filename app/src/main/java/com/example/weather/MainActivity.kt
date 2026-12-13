package com.example.weather

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.example.weather.core.AppLanguage
import com.example.weather.presentation.WeatherApp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(applyLocale(newBase, getStoredLanguage(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val language = if (prefs.getString(KEY_LANGUAGE, "en") == "fa") {
            AppLanguage.PERSIAN
        } else {
            AppLanguage.ENGLISH
        }
        val dark = prefs.getBoolean(KEY_DARK, false)

        setContent {
            WeatherApp(
                application = application,
                initialLanguage = language,
                initialDark = dark,
                onLanguageChanged = { selected ->
                    prefs.edit().putString(KEY_LANGUAGE, selected.code).apply()
                    recreate()
                },
                onThemeChanged = { selected ->
                    prefs.edit().putBoolean(KEY_DARK, selected).apply()
                }
            )
        }
    }

    private fun getStoredLanguage(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "en") ?: "en"

    private fun applyLocale(context: Context, language: String): Context {
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)
        val config = context.resources.configuration
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    companion object {
        const val PREFS = "weather_preferences"
        const val KEY_LANGUAGE = "language"
        const val KEY_DARK = "dark_theme"
    }
}