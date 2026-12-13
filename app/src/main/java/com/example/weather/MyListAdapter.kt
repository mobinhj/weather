package com.example.weather

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.Adapter
import com.example.weather.Retrofit.DailyForecastItem
import com.example.weather.R


class MyListAdapter(private val exampleList: List<DailyForecastItem>) :
    Adapter<MyListAdapter.ExampleViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExampleViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.layout_adapter ,parent ,false )
        return ExampleViewHolder(itemView)
    }
    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: ExampleViewHolder, position: Int) {
        val currentItem = exampleList[position]
        holder.day.text = currentItem.formattedDate
        holder.tMax.text = "${currentItem.highTemperature.toInt()}°"
        holder.tMin.text = "${currentItem.lowTemperature.toInt()}°"
        holder.description.text = currentItem.weatherDescriptionText
    }
    override fun getItemCount() = exampleList.size
    class ExampleViewHolder(itemView:View ) : RecyclerView.ViewHolder(itemView){
        val day: TextView = itemView.findViewById(R.id.day)
        val tMax: TextView = itemView.findViewById(R.id.tMaxD)
        val tMin: TextView = itemView.findViewById(R.id.tMinD)
        val description: TextView = itemView.findViewById(R.id.weatherD)
    }
}