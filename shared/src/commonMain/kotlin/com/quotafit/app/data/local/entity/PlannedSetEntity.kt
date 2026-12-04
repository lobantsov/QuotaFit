package com.quotafit.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A set planned ahead for an exercise of a workout, with the weight and reps to aim for. Done sets live
 * in [SetLogEntity]; this row only suggests what set [setNumber] should be.
 */
@Entity(
    tableName = "planned_sets",
    foreignKeys = [
        ForeignKey(entity = ExerciseLogEntity::class, parentColumns = ["id"], childColumns = ["exerciseLogId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["exerciseLogId", "setNumber"], unique = true)]
)
data class PlannedSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseLogId: Long,
    val setNumber: Int,
    val weight: Double,
    val reps: Int,
    /** Right side of a one-sided exercise; [weight] and [reps] are then the left side. */
    val weightRight: Double? = null,
    val repsRight: Int? = null,
    @ColumnInfo(defaultValue = "0") val isWarmup: Boolean = false,
    /** Rest after this set, in seconds; null uses the exercise's rest. */
    val restSeconds: Int? = null
)
