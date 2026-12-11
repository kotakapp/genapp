package com.genapp.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genapp.app.data.model.ConsensusWeather
import com.genapp.app.data.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val consensus: ConsensusWeather) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherViewModel(
    private val repository: WeatherRepository = WeatherRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _currentCity = MutableStateFlow("Москва")
    val currentCity: StateFlow<String> = _currentCity.asStateFlow()

    init {
        loadWeather("Москва")
    }

    fun loadWeather(city: String) {
        val trimmed = city.trim()
        if (trimmed.isEmpty()) return

        _currentCity.value = trimmed
        _uiState.value = WeatherUiState.Loading

        viewModelScope.launch {
            try {
                val result = repository.getConsensusWeather(trimmed)
                _uiState.value = WeatherUiState.Success(result)
            } catch (e: Exception) {
                _uiState.value = WeatherUiState.Error(
                    e.localizedMessage ?: "Не удалось получить сводку погоды"
                )
            }
        }
    }

    fun refresh() {
        loadWeather(_currentCity.value)
    }
}
