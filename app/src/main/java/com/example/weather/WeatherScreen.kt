package com.example.weather

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen() {
    val viewModel: WeatherViewModel = koinViewModel()
    val state = viewModel.uiState
    var cityText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Стан для випадаючого списку міст
    val filteredCities = viewModel.filteredCities
    var expanded by remember { mutableStateOf(false) }

    // Слідкуємо за зміною тексту для автопошуку
    LaunchedEffect(cityText) {
        viewModel.onSearchQueryChanged(cityText)
        expanded = filteredCities.isNotEmpty()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
        ) {
            // --- БЛОК ПОШУКУ ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    // Тепер zIndex буде працювати коректно
                    .zIndex(1f)
            ) {
                OutlinedTextField(
                    value = cityText,
                    onValueChange = { cityText = it },
                    label = { Text("Введіть місто...") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = {
                            viewModel.loadWeather(cityText)
                            keyboardController?.hide()
                            expanded = false
                        }) {
                            Icon(Icons.Default.Search, "Пошук")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        viewModel.loadWeather(cityText)
                        keyboardController?.hide()
                        expanded = false
                    })
                )

                // Випадаючий список міст
                // ВИПРАВЛЕНО: Використовуємо повну назву пакету, щоб уникнути конфлікту з ColumnScope
                androidx.compose.animation.AnimatedVisibility(visible = expanded && cityText.length >= 2) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 60.dp) // Відступ від текстового поля
                            .heightIn(max = 200.dp),
                        elevation = CardDefaults.cardElevation(8.dp)
                    ) {
                        LazyColumn {
                            items(filteredCities) { city ->
                                Text(
                                    text = city,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            cityText = city
                                            viewModel.loadWeather(city)
                                            keyboardController?.hide()
                                            expanded = false
                                        }
                                        .padding(16.dp)
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // --- КОНТЕНТ ПОГОДИ ---
            when (state) {
                is WeatherUiState.Empty -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Search, null, Modifier.size(64.dp), tint = Color.Gray)
                            Spacer(Modifier.height(16.dp))
                            Text("Знайдіть своє місто", style = MaterialTheme.typography.titleLarge, color = Color.Gray)
                        }
                    }
                }
                is WeatherUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is WeatherUiState.Error -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                    }
                }
                is WeatherUiState.Success -> {
                    WeatherContent(state)
                }
            }
        }
    }
}

@Composable
fun WeatherContent(data: WeatherUiState.Success) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Головна картка (Поточна погода)
        item {
            MainWeatherCard(data.current)
        }

        // 2. Заголовок "Сьогодні"
        item {
            Text(
                text = "Сьогодні (кожні 3 год)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
        }

        // 3. Горизонтальний список (Погодинно)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(data.hourly) { item ->
                    HourlyForecastItem(item)
                }
            }
        }

        // 4. Заголовок "На тиждень"
        item {
            Text(
                text = "Прогноз на тиждень",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
        }

        // 5. Вертикальний список (Дні тижня)
        items(data.daily) { item ->
            DailyForecastItem(item)
        }
    }
}

@Composable
fun MainWeatherCard(current: WeatherResponse) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(current.name, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                SimpleDateFormat("EEEE, d MMMM", Locale("uk", "UA")).format(Date()),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(16.dp))

            val iconUrl = "https://openweathermap.org/img/wn/${current.weather.firstOrNull()?.icon}@4x.png"
            AsyncImage(
                model = iconUrl,
                contentDescription = null,
                modifier = Modifier.size(120.dp)
            )

            Text(
                "${current.main.temp.toInt()}°",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                current.weather.firstOrNull()?.description?.replaceFirstChar { it.uppercase() } ?: "",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                WeatherInfoItem("Вологість", "${current.main.humidity}%")
                WeatherInfoItem("Відчувається", "${current.main.feels_like.toInt()}°")
            }
        }
    }
}

@Composable
fun WeatherInfoItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    }
}

@Composable
fun HourlyForecastItem(item: ForecastItem) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val date = Date(item.dt * 1000)
            Text(SimpleDateFormat("HH:mm").format(date), style = MaterialTheme.typography.bodySmall)

            val iconUrl = "https://openweathermap.org/img/wn/${item.weather.firstOrNull()?.icon}.png"
            AsyncImage(model = iconUrl, contentDescription = null, modifier = Modifier.size(40.dp))

            Text("${item.main.temp.toInt()}°", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DailyForecastItem(item: ForecastItem) {
    val date = Date(item.dt * 1000)
    val dayName = SimpleDateFormat("EEEE", Locale("uk", "UA")).format(date)
        .replaceFirstChar { it.uppercase() }
    val dateStr = SimpleDateFormat("d MMM", Locale("uk", "UA")).format(date)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(dayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(dateStr, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val iconUrl = "https://openweathermap.org/img/wn/${item.weather.firstOrNull()?.icon}.png"
                AsyncImage(model = iconUrl, contentDescription = null, modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(8.dp))
                Text("${item.main.temp.toInt()}°", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}