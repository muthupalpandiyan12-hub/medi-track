package com.example.healthconnect

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey
    val id: Int = 1,
    val name: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val height: String = "",
    val weight: String = "",
    val targetSteps: Int = 10000,
    val targetCalories: Int = 500,
    val targetDistance: Float = 5f,
    val targetSleep: Int = 8
)
