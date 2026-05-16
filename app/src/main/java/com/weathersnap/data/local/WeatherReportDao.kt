package com.weathersnap.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: WeatherReport): Long

    @Query("SELECT * FROM weather_reports ORDER BY savedAt DESC")
    fun getAllReports(): Flow<List<WeatherReport>>

    @Delete
    suspend fun deleteReport(report: WeatherReport)
}
