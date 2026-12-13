package com.example.weather.Database.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.weather.R
import com.example.weather.Retrofit.DailyForecastItem

class DailyForecastAdapter(private val forecastList: List<DailyForecastItem>) :
    RecyclerView.Adapter<DailyForecastAdapter.ForecastViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ForecastViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_daily_forecast, parent, false)
        return ForecastViewHolder(view)
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: ForecastViewHolder, position: Int) {
        val item = forecastList[position]
        holder.dayOfWeekText.text = if (item.dayOfWeek.isNotBlank()) item.dayOfWeek else item.date
        holder.dateText.text = item.formattedDate
        holder.weatherIcon.setImageResource(item.iconResId)
        holder.conditionText.text = item.weatherDescriptionText
        holder.maxTempText.text = "${item.highTemperature.toInt()}°"
        holder.minTempText.text = "${item.lowTemperature.toInt()}°"
    }

    override fun getItemCount(): Int = forecastList.size

    class ForecastViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val dayOfWeekText: TextView = itemView.findViewById(R.id.textDayOfWeek)
        val dateText: TextView = itemView.findViewById(R.id.textDate)
        val weatherIcon: ImageView = itemView.findViewById(R.id.imageWeatherIcon)
        val conditionText: TextView = itemView.findViewById(R.id.textCondition)
        val maxTempText: TextView = itemView.findViewById(R.id.textMaxTemp)
        val minTempText: TextView = itemView.findViewById(R.id.textMinTemp)
    }
}
