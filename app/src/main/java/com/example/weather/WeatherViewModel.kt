package com.example.weather

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class WeatherUiState {
    object Empty : WeatherUiState()
    object Loading : WeatherUiState()
    data class Success(
        val current: WeatherResponse,
        val hourly: List<ForecastItem>,
        val daily: List<ForecastItem>
    ) : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

class WeatherViewModel(private val api: WeatherApi) : ViewModel() {
    var uiState: WeatherUiState by mutableStateOf(WeatherUiState.Empty)
        private set


    private val allCities = listOf(
        "Kyiv", "Lviv", "Kharkiv", "Odesa", "Dnipro", "Zaporizhzhia",
        "Vinnytsia", "Poltava", "Chernihiv", "Cherkasy", "Zhytomyr",
        "Sumy", "Rivne", "Ivano-Frankivsk", "Ternopil", "Lutsk",
        "Uzhhorod", "Chernivtsi", "Kropyvnytskyi", "Mykolaiv", "Kherson"
    )


    var filteredCities: List<String> by mutableStateOf(emptyList())
        private set


    private val API_KEY = "1ce9609d337bc0a21cddef208431e631"

    // Функція пошуку міст для випадаючого списку
    fun onSearchQueryChanged(query: String) {
        filteredCities = if (query.length >= 2) {
            allCities.filter { it.contains(query, ignoreCase = true) }
        } else {
            emptyList()
        }
    }

    fun loadWeather(city: String) {
        if (city.isBlank()) return
        uiState = WeatherUiState.Loading


        filteredCities = emptyList()

        viewModelScope.launch {
            try {
                val current = api.getCurrentWeather(city, API_KEY)
                val forecast = api.getForecast(city, API_KEY)


                val hourlyForecast = forecast.list.take(8)


                val dailyForecast = forecast.list
                    .groupBy { item ->

                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(item.dt * 1000))
                    }
                    .mapValues { entry ->

                        entry.value.minByOrNull { Math.abs(it.dtTxt.substring(11, 13).toInt() - 12) }
                    }
                    .values
                    .filterNotNull()
                    .drop(1) // Відкидаємо поточний день, бо він вже є зверху

                uiState = WeatherUiState.Success(current, hourlyForecast, dailyForecast)
            } catch (e: Exception) {
                uiState = WeatherUiState.Error("Помилка: ${e.localizedMessage}. Перевірте місто або ключ.")
            }
        }
    }
}