package com.weathersnap.presentation.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.weathersnap.data.local.WeatherReport
import com.weathersnap.data.repository.ReportRepository
import com.weathersnap.domain.model.WeatherData
import com.weathersnap.domain.state.SaveState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        private const val KEY_NOTES = "notes"
        private const val KEY_IMAGE_PATH = "imagePath"
        private const val KEY_ORIG_SIZE = "origSize"
        private const val KEY_COMP_SIZE = "compSize"
        private const val KEY_WEATHER_JSON = "weatherJson"
    }

    private val gson = Gson()

    val notes = savedStateHandle.getStateFlow(KEY_NOTES, "")
    val capturedImagePath = savedStateHandle.getStateFlow<String?>(KEY_IMAGE_PATH, null)
    val originalSizeBytes = savedStateHandle.getStateFlow(KEY_ORIG_SIZE, 0L)
    val compressedSizeBytes = savedStateHandle.getStateFlow(KEY_COMP_SIZE, 0L)

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    var weatherSnapshot: WeatherData? = null
        private set

    init {
        // Restore weather snapshot if it exists in saved state
        val savedJson = savedStateHandle.get<String>(KEY_WEATHER_JSON)
        if (savedJson != null) {
            weatherSnapshot = gson.fromJson(savedJson, WeatherData::class.java)
        }
    }

    fun initWeather(weatherJson: String) {
        if (weatherSnapshot == null) {
            weatherSnapshot = gson.fromJson(weatherJson, WeatherData::class.java)
            savedStateHandle[KEY_WEATHER_JSON] = weatherJson
        }
    }

    fun onNotesChanged(text: String) {
        savedStateHandle[KEY_NOTES] = text
    }

    fun onImageCaptured(rawPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val rawFile = File(rawPath)
                if (!rawFile.exists()) return@launch

                val bitmap = BitmapFactory.decodeFile(rawFile.absolutePath)
                val compressedFile = File(context.filesDir, "compressed_${System.currentTimeMillis()}.jpg")
                val outputStream = FileOutputStream(compressedFile)
                
                bitmap.compress(Bitmap.CompressFormat.JPEG, 60, outputStream)
                outputStream.flush()
                outputStream.close()

                val origSize = rawFile.length()
                val compSize = compressedFile.length()

                withContext(Dispatchers.Main) {
                    savedStateHandle[KEY_IMAGE_PATH] = compressedFile.absolutePath
                    savedStateHandle[KEY_ORIG_SIZE] = origSize
                    savedStateHandle[KEY_COMP_SIZE] = compSize
                }

                // Delete raw file to save space
                rawFile.delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveReport() {
        val weather = weatherSnapshot ?: return
        val imagePath = capturedImagePath.value ?: return

        viewModelScope.launch(Dispatchers.IO) {
            _saveState.value = SaveState.Saving
            try {
                val report = WeatherReport(
                    cityName = weather.cityName,
                    temperature = weather.temperature,
                    condition = weather.condition,
                    humidity = weather.humidity,
                    windSpeed = weather.windSpeed,
                    pressure = weather.pressure,
                    latitude = weather.latitude,
                    longitude = weather.longitude,
                    imagePath = imagePath,
                    originalSizeBytes = originalSizeBytes.value,
                    compressedSizeBytes = compressedSizeBytes.value,
                    notes = notes.value,
                    savedAt = System.currentTimeMillis()
                )
                repository.saveReport(report)
                withContext(Dispatchers.Main) {
                    _saveState.value = SaveState.Success
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _saveState.value = SaveState.Error(e.message ?: "Failed to save report")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // If the view model is cleared and we didn't save successfully, delete the temp file
        if (saveState.value !is SaveState.Success) {
            val path = capturedImagePath.value
            if (path != null) {
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            }
        }
    }
}
