package com.weathersnap.domain.state

import com.weathersnap.domain.model.WeatherData

sealed class WeatherState {
    object Idle : WeatherState()
    object Loading : WeatherState()
    data class Success(val data: WeatherData) : WeatherState()
    data class Error(val message: String) : WeatherState()
}
