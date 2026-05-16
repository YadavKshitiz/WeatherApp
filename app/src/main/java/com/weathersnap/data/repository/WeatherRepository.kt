package com.weathersnap.data.repository

import com.weathersnap.data.network.GeocodingApiService
import com.weathersnap.data.network.WeatherApiService
import com.weathersnap.data.network.WeatherCodeMapper
import com.weathersnap.domain.model.CityResult
import com.weathersnap.domain.model.WeatherData
import com.weathersnap.domain.state.CitySearchState
import com.weathersnap.domain.state.WeatherState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val geocodingApiService: GeocodingApiService,
    private val weatherApiService: WeatherApiService
) {
    private val cityCache = mutableMapOf<String, List<CityResult>>()

    fun searchCities(query: String): Flow<CitySearchState> = flow {
        if (query.isBlank()) {
            emit(CitySearchState.Idle)
            return@flow
        }
        
        val cached = cityCache[query]
        if (cached != null) {
            if (cached.isEmpty()) {
                emit(CitySearchState.Empty)
            } else {
                emit(CitySearchState.Success(cached))
            }
            return@flow
        }

        emit(CitySearchState.Loading)
        try {
            val response = geocodingApiService.searchCities(name = query)
            val results = response.results
            if (results.isNullOrEmpty()) {
                cityCache[query] = emptyList()
                emit(CitySearchState.Empty)
            } else {
                val cityResults = results.map {
                    CityResult(
                        id = it.id,
                        name = it.name,
                        country = it.country,
                        region = it.admin1,
                        latitude = it.latitude,
                        longitude = it.longitude
                    )
                }
                cityCache[query] = cityResults
                emit(CitySearchState.Success(cityResults))
            }
        } catch (e: Exception) {
            emit(CitySearchState.Error(e.message ?: "An error occurred"))
        }
    }

    fun getWeather(city: CityResult): Flow<WeatherState> = flow {
        emit(WeatherState.Loading)
        try {
            val response = weatherApiService.getCurrentWeather(
                latitude = city.latitude,
                longitude = city.longitude
            )
            val current = response.current
            val weatherData = WeatherData(
                cityName = city.name,
                temperature = current.temperature2m,
                condition = WeatherCodeMapper.getConditionString(current.weatherCode),
                humidity = current.relativeHumidity2m,
                windSpeed = current.windSpeed10m,
                pressure = current.surfacePressure,
                latitude = city.latitude,
                longitude = city.longitude
            )
            emit(WeatherState.Success(weatherData))
        } catch (e: Exception) {
            emit(WeatherState.Error(e.message ?: "An error occurred fetching weather"))
        }
    }
}
