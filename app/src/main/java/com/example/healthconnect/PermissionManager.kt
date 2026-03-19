package com.example.healthconnect

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord

class PermissionManager {

    val permissions = setOf(
        // Steps - Read only
        HealthPermission.getReadPermission(StepsRecord::class),
        // Heart Rate - Read only
        HealthPermission.getReadPermission(HeartRateRecord::class),
        // Sleep - Read only
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        // Distance - Read only
        HealthPermission.getReadPermission(DistanceRecord::class),
        // Calories - Read only
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    )
}
