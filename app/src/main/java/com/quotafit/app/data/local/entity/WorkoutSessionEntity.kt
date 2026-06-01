package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startTime: Long? = null,
    val endTime: Long? = null,
    val isTemplate: Boolean = false,
    val note: String? = null
)