package com.example.weather.Fragments.PagerAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.weather.Fragments.CityWeatherFragment
import com.example.weather.Fragments.HistoryFragment
import com.example.weather.Fragments.LocationWeatherFragment

internal class PagerViewAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> CityWeatherFragment()
            1 -> LocationWeatherFragment()
            else -> HistoryFragment()
        }
    }

    override fun getItemCount() = 3

    fun getPageTitle(position: Int): String {
        return when (position) {
            0 -> "City Weather"
            1 -> "Location Weather"
            else -> "History"
        }
    }
}