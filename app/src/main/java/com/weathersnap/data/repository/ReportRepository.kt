package com.weathersnap.data.repository

import com.weathersnap.data.local.WeatherReport
import com.weathersnap.data.local.WeatherReportDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val dao: WeatherReportDao
) {
    fun getAllReports(): Flow<List<WeatherReport>> {
        return dao.getAllReports()
    }

    suspend fun saveReport(report: WeatherReport): Long = withContext(Dispatchers.IO) {
        dao.insertReport(report)
    }

    suspend fun deleteReport(report: WeatherReport) = withContext(Dispatchers.IO) {
        dao.deleteReport(report)
    }
}
