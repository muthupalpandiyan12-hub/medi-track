package com.example.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class WeeklyStatsRepository(private val client: HealthConnectClient) {

    data class DailySteps(
        val date: LocalDate,
        val steps: Long
    )

    data class DailyCalories(
        val date: LocalDate,
        val calories: Double
    )

    suspend fun getWeeklySteps(): List<DailySteps> {
        val result = mutableListOf<DailySteps>()
        val today = LocalDate.now()

        for (i in 6 downTo 0) {
            val date = today.minusDays(i.toLong())
            val startOfDay = date.atStartOfDay(ZoneId.systemDefault()).toInstant()
            val endOfDay = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()

            try {
                val request = ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
                )
                val response = client.readRecords(request)
                val steps = response.records.sumOf { it.count }
                result.add(DailySteps(date, steps))
            } catch (e: Exception) {
                result.add(DailySteps(date, 0))
            }
        }

        return result
    }

    suspend fun getWeeklyCalories(): List<DailyCalories> {
        val result = mutableListOf<DailyCalories>()
        val today = LocalDate.now()

        for (i in 6 downTo 0) {
            val date = today.minusDays(i.toLong())
            val startOfDay = date.atStartOfDay(ZoneId.systemDefault()).toInstant()
            val endOfDay = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()

            try {
                val request = ReadRecordsRequest(
                    recordType = ActiveCaloriesBurnedRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
                )
                val response = client.readRecords(request)
                val calories = response.records.sumOf { it.energy.inKilocalories }
                result.add(DailyCalories(date, calories))
            } catch (e: Exception) {
                result.add(DailyCalories(date, 0.0))
            }
        }

        return result
    }
}
