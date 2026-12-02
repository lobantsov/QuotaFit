package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "set_logs",
    foreignKeys = [
        ForeignKey(entity = ExerciseLogEntity::class, parentColumns = ["id"], childColumns = ["exerciseLogId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("exerciseLogId")]
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseLogId: Long,
    val setNumber: Int,
    val weight: Double,
    val reps: Int,
    val isCompleted: Boolean = true,
    /** Right side of a one-sided exercise; [weight] and [reps] are then the left side. Null otherwise. */
    val weightRight: Double? = null,
    val repsRight: Int? = null
)