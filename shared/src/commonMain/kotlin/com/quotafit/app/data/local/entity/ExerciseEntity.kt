package com.quotafit.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val equipment: String,
    /** Weight the person currently trains with; updated by every logged set. */
    val workingWeight: Double? = null,
    /** One arm, leg or side at a time: every set then has a left and a right part. */
    @ColumnInfo(defaultValue = "0") val isUnilateral: Boolean = false,
    /** Hidden from the catalog and the picker; kept because past workouts use it. */
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    /** [com.quotafit.app.domain.model.ExerciseRole] by name: how much it counts for its muscle group's progress. */
    @ColumnInfo(defaultValue = "MAIN") val role: String = "MAIN",
    /** Body weight is lifted too (pull-ups, dips); the logged weight is what is added. */
    @ColumnInfo(defaultValue = "0") val isBodyweight: Boolean = false,
    /** Rest between sets in seconds; null when the person has not set one. */
    val restSeconds: Int? = null
)