package com.example.weather.Fragments

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.weather.Database.Adapter.CityAdapter
import com.example.weather.Database.CitiesDBHelper
import com.example.weather.Database.CityModel
import com.example.weather.databinding.FragmentHistoryBinding

class HistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var citiesDBHelper: CitiesDBHelper

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        citiesDBHelper = CitiesDBHelper(requireContext())
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    @SuppressLint("SetTextI18n")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val cities = citiesDBHelper.readAllCities()
        val list = mutableListOf<CityModel>()
        for (i in cities.indices) {
            list.add(cities[i])
        }
        binding.recyclerViewDatabase.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = CityAdapter(list)
        }
        binding.database.text = "Fetched ${cities.size} city"
        binding.database.setTextColor(Color.parseColor("#0aad3f"))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
