package com.example.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class HealthDataRepository(private val client: HealthConnectClient) {

    // ==================== READ FUNCTIONS ====================

    suspend fun readTodaySteps(): Long {
        val request = ReadRecordsRequest(
            recordType = StepsRecord::class,
            timeRangeFilter = TimeRangeFilter.between(
                Instant.now().minus(7, ChronoUnit.DAYS),  // Changed from 1 day to 7 days
                Instant.now()
            )
        )
        val response = client.readRecords(request)
        return response.records.sumOf { it.count }
    }

    suspend fun readTodayHeartRate(): HeartRateData? {
        val now = Instant.now()
        val startOfDay = now.minus(7, ChronoUnit.DAYS)  // Changed from 1 day to 7 days

        val request = ReadRecordsRequest(
            recordType = HeartRateRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
        )

        return try {
            val response = client.readRecords(request)

            if (response.records.isEmpty()) {
                null
            } else {
                // Get all samples from all records and find the latest
                val allSamples = response.records.flatMap { it.samples }
                val latestSample = allSamples.maxByOrNull { it.time }

                latestSample?.let {
                    HeartRateData(
                        bpm = it.beatsPerMinute.toInt(),
                        time = it.time
                    )
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun readTodaySleep(): SleepData? {
        val request = ReadRecordsRequest(
            recordType = SleepSessionRecord::class,
            timeRangeFilter = TimeRangeFilter.between(
                Instant.now().minus(7, ChronoUnit.DAYS),  // Changed from 2 days to 7 days
                Instant.now()
            )
        )

        return try {
            val response = client.readRecords(request)

            // Get the most recent sleep session
            val latestSleep = response.records
                .filter { it.title != null }
                .maxByOrNull { it.startTime }

            latestSleep?.let { sleep ->
                val duration = Duration.between(sleep.startTime, sleep.endTime)
                SleepData(
                    durationMinutes = duration.toMinutes(),
                    startTime = sleep.startTime,
                    endTime = sleep.endTime
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun readTodayDistance(): Double {
        val request = ReadRecordsRequest(
            recordType = DistanceRecord::class,
            timeRangeFilter = TimeRangeFilter.between(
                Instant.now().minus(7, ChronoUnit.DAYS),  // Changed from 1 day to 7 days
                Instant.now()
            )
        )

        return try {
            val response = client.readRecords(request)
            response.records.sumOf { it.distance.inMeters }
        } catch (e: Exception) {
            0.0
        }
    }

    suspend fun readTodayCalories(): Double {
        val request = ReadRecordsRequest(
            recordType = ActiveCaloriesBurnedRecord::class,
            timeRangeFilter = TimeRangeFilter.between(
                Instant.now().minus(7, ChronoUnit.DAYS),  // Changed from 1 day to 7 days
                Instant.now()
            )
        )

        return try {
            val response = client.readRecords(request)
            response.records.sumOf { it.energy.inKilocalories }
        } catch (e: Exception) {
            0.0
        }
    }

    suspend fun readStepsForDaysAgo(daysAgo: Int): Long {
        val now = Instant.now()
        val startTime = now.minus(daysAgo.toLong() + 1, ChronoUnit.DAYS)
        val endTime = now.minus(daysAgo.toLong(), ChronoUnit.DAYS)

        val request = ReadRecordsRequest(
            recordType = StepsRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )

        return try {
            val response = client.readRecords(request)
            response.records.sumOf { it.count }
        } catch (e: Exception) {
            0L
        }
    }

    suspend fun readDistanceForDaysAgo(daysAgo: Int): Double {
        val now = Instant.now()
        val startTime = now.minus(daysAgo.toLong() + 1, ChronoUnit.DAYS)
        val endTime = now.minus(daysAgo.toLong(), ChronoUnit.DAYS)

        val request = ReadRecordsRequest(
            recordType = DistanceRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )

        return try {
            val response = client.readRecords(request)
            response.records.sumOf { it.distance.inMeters }
        } catch (e: Exception) {
            0.0
        }
    }

    suspend fun readCaloriesForDaysAgo(daysAgo: Int): Double {
        val now = Instant.now()
        val startTime = now.minus(daysAgo.toLong() + 1, ChronoUnit.DAYS)
        val endTime = now.minus(daysAgo.toLong(), ChronoUnit.DAYS)

        val request = ReadRecordsRequest(
            recordType = ActiveCaloriesBurnedRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )

        return try {
            val response = client.readRecords(request)
            response.records.sumOf { it.energy.inKilocalories }
        } catch (e: Exception) {
            0.0
        }
    }

    // ==================== TRENDS DATA FUNCTIONS ====================

    suspend fun getStepsData(startDate: LocalDate, endDate: LocalDate): List<Long> {
        val data = mutableListOf<Long>()
        var currentDate = startDate

        while (!currentDate.isAfter(endDate)) {
            val daysAgo = ChronoUnit.DAYS.between(currentDate, LocalDate.now()).toInt()
            val steps = readStepsForDaysAgo(daysAgo)
            data.add(steps)
            currentDate = currentDate.plusDays(1)
        }

        return data
    }

    suspend fun getHeartPointsData(startDate: LocalDate, endDate: LocalDate): List<Long> {
        val data = mutableListOf<Long>()
        var currentDate = startDate

        while (!currentDate.isAfter(endDate)) {
            val daysAgo = ChronoUnit.DAYS.between(currentDate, LocalDate.now()).toInt()
            val heartPoints = calculateHeartPointsForDaysAgo(daysAgo)
            data.add(heartPoints)
            currentDate = currentDate.plusDays(1)
        }

        return data
    }

    suspend fun getEnergyData(startDate: LocalDate, endDate: LocalDate): List<Long> {
        val data = mutableListOf<Long>()
        var currentDate = startDate

        while (!currentDate.isAfter(endDate)) {
            val daysAgo = ChronoUnit.DAYS.between(currentDate, LocalDate.now()).toInt()
            val calories = readCaloriesForDaysAgo(daysAgo)
            data.add(calories.toLong())
            currentDate = currentDate.plusDays(1)
        }

        return data
    }

    private suspend fun calculateHeartPointsForDaysAgo(daysAgo: Int): Long {
        // Heart Points are calculated based on heart rate zones
        // Different intensities give different points per minute
        val now = Instant.now()
        val startTime = now.minus(daysAgo.toLong() + 1, ChronoUnit.DAYS)
        val endTime = now.minus(daysAgo.toLong(), ChronoUnit.DAYS)

        val request = ReadRecordsRequest(
            recordType = HeartRateRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )

        return try {
            val response = client.readRecords(request)
            var totalPoints = 0L

            for (record in response.records) {
                for (i in 0 until record.samples.size - 1) {
                    val currentSample = record.samples[i]
                    val nextSample = record.samples[i + 1]

                    val durationMinutes = Duration.between(currentSample.time, nextSample.time).toMinutes()
                    val bpm = currentSample.beatsPerMinute.toInt()

                    // Calculate heart points based on intensity
                    val points = when {
                        bpm >= 140 -> durationMinutes * 3  // Vigorous
                        bpm >= 120 -> durationMinutes * 2  // Moderate
                        bpm >= 100 -> durationMinutes * 1  // Light
                        else -> 0
                    }
                    totalPoints += points
                }
            }

            totalPoints
        } catch (e: Exception) {
            0L
        }
    }

    // ==================== DETAILED DATA FUNCTIONS ====================

    suspend fun getStepsForDate(date: LocalDate): Long {
        val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
        return readStepsForDaysAgo(daysAgo)
    }

    suspend fun getStepsForWeek(weekNumber: Int): List<Long> {
        val data = mutableListOf<Long>()
        val endDate = LocalDate.now().minus((weekNumber - 1) * 7L, ChronoUnit.DAYS)
        val startDate = endDate.minusDays(6)

        for (i in 0..6) {
            val date = startDate.plusDays(i.toLong())
            val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
            data.add(readStepsForDaysAgo(daysAgo))
        }

        return data
    }

    suspend fun getStepsForMonth(year: Int, month: Int): List<Long> {
        val data = mutableListOf<Long>()
        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()

        for (day in 1..daysInMonth) {
            val date = LocalDate.of(year, month, day)
            if (!date.isAfter(LocalDate.now())) {
                val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
                data.add(readStepsForDaysAgo(daysAgo))
            }
        }

        return data
    }

    suspend fun getHeartPointsForDate(date: LocalDate): Long {
        val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
        return calculateHeartPointsForDaysAgo(daysAgo)
    }

    suspend fun getHeartPointsForWeek(weekNumber: Int): List<Long> {
        val data = mutableListOf<Long>()
        val endDate = LocalDate.now().minus((weekNumber - 1) * 7L, ChronoUnit.DAYS)
        val startDate = endDate.minusDays(6)

        for (i in 0..6) {
            val date = startDate.plusDays(i.toLong())
            val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
            data.add(calculateHeartPointsForDaysAgo(daysAgo))
        }

        return data
    }

    suspend fun getHeartPointsForMonth(year: Int, month: Int): List<Long> {
        val data = mutableListOf<Long>()
        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()

        for (day in 1..daysInMonth) {
            val date = LocalDate.of(year, month, day)
            if (!date.isAfter(LocalDate.now())) {
                val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
                data.add(calculateHeartPointsForDaysAgo(daysAgo))
            }
        }

        return data
    }

    suspend fun getEnergyForDate(date: LocalDate): Long {
        val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
        return readCaloriesForDaysAgo(daysAgo).toLong()
    }

    suspend fun getEnergyForWeek(weekNumber: Int): List<Long> {
        val data = mutableListOf<Long>()
        val endDate = LocalDate.now().minus((weekNumber - 1) * 7L, ChronoUnit.DAYS)
        val startDate = endDate.minusDays(6)

        for (i in 0..6) {
            val date = startDate.plusDays(i.toLong())
            val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
            data.add(readCaloriesForDaysAgo(daysAgo).toLong())
        }

        return data
    }

    suspend fun getEnergyForMonth(year: Int, month: Int): List<Long> {
        val data = mutableListOf<Long>()
        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()

        for (day in 1..daysInMonth) {
            val date = LocalDate.of(year, month, day)
            if (!date.isAfter(LocalDate.now())) {
                val daysAgo = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
                data.add(readCaloriesForDaysAgo(daysAgo).toLong())
            }
        }

        return data
    }
}

data class HeartRateData(
    val bpm: Int,
    val time: Instant
)

data class SleepData(
    val durationMinutes: Long,
    val startTime: Instant,
    val endTime: Instant
) {
    fun getFormattedDuration(): String {
        val hours = durationMinutes / 60
        val minutes = durationMinutes % 60
        return if (hours > 0) {
            "${hours}h ${minutes}m"
        } else {
            "${minutes}m"
        }
    }

    fun getDetailedDuration(): String {
        val hours = durationMinutes / 60
        val minutes = durationMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun getSleepQuality(): String {
        return when {
            durationMinutes >= 420 -> "Excellent" // 7+ hours
            durationMinutes >= 360 -> "Good"      // 6+ hours
            durationMinutes >= 300 -> "Fair"      // 5+ hours
            else -> "Poor"
        }
    }

    fun getSleepQualityColor(): Int {
        return when {
            durationMinutes >= 420 -> 0xFF4CAF50.toInt() // Green
            durationMinutes >= 360 -> 0xFF8BC34A.toInt() // Light Green
            durationMinutes >= 300 -> 0xFFFF9800.toInt()  // Orange
            else -> 0xFFF44336.toInt() // Red
        }
    }
}
