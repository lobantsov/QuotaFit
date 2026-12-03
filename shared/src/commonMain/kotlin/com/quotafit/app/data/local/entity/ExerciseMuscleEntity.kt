package com.quotafit.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget

/** A muscle an exercise works: [muscle] and [involvement] by name ([Muscle], [Involvement]). */
@Entity(
    tableName = "exercise_muscles",
    primaryKeys = ["exerciseId", "muscle"],
    foreignKeys = [ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"],
        onDelete = ForeignKey.CASCADE)],
    indices = [Index("muscle")]
)
data class ExerciseMuscleEntity(val exerciseId: Long, val muscle: String, val involvement: String)

fun MuscleTarget.toEntity(exerciseId: Long) = ExerciseMuscleEntity(exerciseId, muscle.name, involvement.name)

/** Rows with a muscle or involvement this version does not know are skipped. */
fun List<ExerciseMuscleEntity>.toTargets(): List<MuscleTarget> = mapNotNull { row ->
    MuscleTarget(Muscle.fromOrNull(row.muscle) ?: return@mapNotNull null,
        Involvement.fromOrNull(row.involvement) ?: return@mapNotNull null)
}.sortedBy { it.muscle.ordinal }
