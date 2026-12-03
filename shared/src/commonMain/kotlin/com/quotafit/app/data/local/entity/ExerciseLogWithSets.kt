package com.quotafit.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ExerciseLogWithSets(
    @Embedded val log: ExerciseLogEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseLogId")
    val sets: List<SetLogEntity>,
    /** Sets planned ahead with their weight and reps; empty for a plan that only has a set count. */
    @Relation(parentColumn = "id", entityColumn = "exerciseLogId")
    val plan: List<PlannedSetEntity> = emptyList()
) {
    val sortedSets: List<SetLogEntity> get() = sets.sortedBy { it.setNumber }
    val sortedPlan: List<PlannedSetEntity> get() = plan.sortedBy { it.setNumber }
}
