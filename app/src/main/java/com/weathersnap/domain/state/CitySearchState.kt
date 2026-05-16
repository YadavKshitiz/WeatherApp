package com.weathersnap.domain.state

import com.weathersnap.domain.model.CityResult

sealed class CitySearchState {
    object Idle : CitySearchState()
    object Loading : CitySearchState()
    data class Success(val cities: List<CityResult>) : CitySearchState()
    object Empty : CitySearchState()
    data class Error(val message: String) : CitySearchState()
}
