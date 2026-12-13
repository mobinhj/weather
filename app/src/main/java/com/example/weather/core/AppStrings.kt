package com.example.weather.core

enum class AppLanguage(val code: String) {
    ENGLISH("en"), PERSIAN("fa")
}

class AppStrings(private val appLanguage: AppLanguage) {
    private val fa get() = appLanguage == AppLanguage.PERSIAN
    val city: String get() = if (fa) "شهر" else "City"
    val map: String get() = if (fa) "نقشه" else "Map"
    val history: String get() = if (fa) "تاریخچه" else "History"
    val enterCity: String get() = if (fa) "نام شهر را وارد کنید" else "Enter city name"
    val search: String get() = if (fa) "جستجو" else "Search"
    val loading: String get() = if (fa) "در حال بارگذاری…" else "Loading…"
    val noHistory: String get() = if (fa) "هنوز شهری جستجو نشده است" else "No cities searched yet"
    val historyCount: (Int) -> String get() = { if (fa) "$it شهر دریافت شد" else "Fetched $it cities" }
    val mapHint: String get() = if (fa) "روی نقشه لمس کنید یا نگه دارید تا آب‌وهوا نمایش داده شود" else "Tap or long-press the map to load weather"
    val close: String get() = if (fa) "بستن" else "Close"
    val forecast: String get() = if (fa) "پیش‌بینی ۱۴ روزه" else "14-Day Forecast"
    val unavailable: String get() = if (fa) "داده آب‌وهوا در دسترس نیست" else "Weather data unavailable"
    val networkError: String get() = if (fa) "خطا در اتصال شبکه" else "Network error"
    val cityNotFound: String get() = if (fa) "شهری پیدا نشد" else "City not found"
    val latitude: String get() = if (fa) "عرض جغرافیایی" else "Latitude"
    val longitude: String get() = if (fa) "طول جغرافیایی" else "Longitude"
    val theme: String get() = if (fa) "پوسته" else "Theme"
    val language: String get() = if (fa) "زبان" else "Language"

    fun weatherDescription(code: Int): String = when (code) {
        0 -> if (fa) "آسمان صاف" else "Clear sky"
        1 -> if (fa) "تقریباً صاف" else "Mainly clear"
        2 -> if (fa) "کمی ابری" else "Partly cloudy"
        3 -> if (fa) "ابری" else "Overcast"
        45, 48 -> if (fa) "مه" else "Fog"
        51, 53, 55 -> if (fa) "نم‌نم باران" else "Drizzle"
        61, 63, 65, 80, 81, 82 -> if (fa) "باران" else "Rain"
        71, 73, 75, 77, 85, 86 -> if (fa) "برف" else "Snow"
        95, 96, 99 -> if (fa) "رعد و برق" else "Thunderstorm"
        else -> unavailable
    }
}
