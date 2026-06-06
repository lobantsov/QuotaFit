package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val gender: String,
    val birthDateTimestamp: Long,
    val heightCm: Float,
    val currentWeightKg: Float,
    val activityLevel: String,
    val goal: String
)