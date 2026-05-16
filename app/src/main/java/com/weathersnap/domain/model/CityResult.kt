package com.weathersnap.domain.model

data class CityResult(
    val id: Long,
    val name: String,
    val country: String?,
    val region: String?,
    val latitude: Double,
    val longitude: Double
)
