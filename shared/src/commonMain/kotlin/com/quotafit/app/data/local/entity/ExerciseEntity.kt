package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val equipment: String,
    /** Weight the person currently trains with; updated by every logged set. */
    val workingWeight: Double? = null
)