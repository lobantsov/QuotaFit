package com.quotafit.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercise_logs",
    foreignKeys = [
        ForeignKey(entity = WorkoutSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class ExerciseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    @ColumnInfo(defaultValue = "3") val plannedSets: Int = 3,
    /** Place of the exercise in its workout; the person can change the order. */
    @ColumnInfo(defaultValue = "0") val position: Int = 0,
    /** Rest between sets for this workout (an imported plan); null uses the exercise's own rest. */
    val restSeconds: Int? = null
)