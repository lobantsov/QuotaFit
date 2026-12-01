package com.quotafit.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ExerciseLogWithSets(
    @Embedded val log: ExerciseLogEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseLogId")
    val sets: List<SetLogEntity>
) {
    val sortedSets: List<SetLogEntity> get() = sets.sortedBy { it.setNumber }
}
