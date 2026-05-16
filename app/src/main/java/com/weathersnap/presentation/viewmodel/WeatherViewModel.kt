package com.weathersnap.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weathersnap.data.repository.WeatherRepository
import com.weathersnap.domain.model.CityResult
import com.weathersnap.domain.model.WeatherData
import com.weathersnap.domain.state.CitySearchState
import com.weathersnap.domain.state.WeatherState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val repository: WeatherRepository
) : ViewModel() {

    private val _cityQuery = MutableStateFlow("")
    val cityQuery: StateFlow<String> = _cityQuery.asStateFlow()

    private val _citySearchState = MutableStateFlow<CitySearchState>(CitySearchState.Idle)
    val citySearchState: StateFlow<CitySearchState> = _citySearchState.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherState>(WeatherState.Idle)
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    private val _selectedCity = MutableStateFlow<CityResult?>(null)
    val selectedCity: StateFlow<CityResult?> = _selectedCity.asStateFlow()

    private val _selectedWeather = MutableStateFlow<WeatherData?>(null)
    val selectedWeather: StateFlow<WeatherData?> = _selectedWeather.asStateFlow()

    private var searchJob: Job? = null
    private var weatherJob: Job? = null

    fun onQueryChanged(query: String) {
        _cityQuery.value = query
        searchJob?.cancel()

        if (query.length > 2) {
            searchJob = viewModelScope.launch {
                delay(300) // debounce
                repository.searchCities(query).collect { state ->
                    _citySearchState.value = state
                }
            }
        } else {
            _citySearchState.value = CitySearchState.Idle
        }
    }

    fun onCitySelected(city: CityResult) {
        _selectedCity.value = city
        clearSuggestions()
        
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            repository.getWeather(city).collect { state ->
                _weatherState.value = state
                if (state is WeatherState.Success) {
                    _selectedWeather.value = state.data
                }
            }
        }
    }

    fun clearSuggestions() {
        searchJob?.cancel()
        _cityQuery.value = ""
        _citySearchState.value = CitySearchState.Idle
    }
}
